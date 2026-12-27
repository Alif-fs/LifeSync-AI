package com.example.data.wearsync

import android.util.Log
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SyncStatus
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.repository.ActivityRepository
import com.example.data.repository.HeartRateRepository
import com.example.data.repository.WaterRepository
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Reliable Watch -> Phone repository that:
 * 1) Validates & deduplicates incoming watch health records by unique UUID.
 * 2) Preserves original watch measurement timestamps & tags source as WEAR_OS.
 * 3) Saves locally into Room first (works offline / without internet).
 * 4) Enqueues authorized records for Firebase upload via existing SyncQueueRepository.
 * 5) Sends /lifesync/sync/ack back to the watch node (including for duplicate deliveries).
 */
class WatchToPhoneRepository(
    private val localDb: LifeSyncDatabase,
    private val queueManager: SyncQueueManager,
    private val statusManager: SyncStatusManager,
    private val transport: WearTransport,
    private val activeUserProvider: () -> Pair<String, Boolean>,
    private val isInternetAvailable: () -> Boolean,
    private val triggerCloudUpload: (userId: String) -> Unit
) {
    private val heartRateRepo = HeartRateRepository(localDb, queueManager.cloudSyncQueue)
    private val activityRepo = ActivityRepository(localDb, queueManager.cloudSyncQueue)
    private val waterRepo = WaterRepository(localDb, queueManager.cloudSyncQueue)

    suspend fun handleIncomingEnvelope(
        envelope: WatchHealthEnvelope,
        sourceNodeId: String?
    ): WatchIngestResult {
        val (userId, isAuthorizedCloudUser) = activeUserProvider()

        if (queueManager.isInboundRecordAlreadyProcessed(envelope.entityType, envelope.entityId)) {
            queueManager.recordDuplicateBlocked()
            statusManager.updateCounts(
                duplicatesBlocked = queueManager.duplicateBlockedCount.value
            )
            // Always ACK duplicate deliveries so the watch safely removes the item from its queue
            sendAck(sourceNodeId, envelope, status = "DUPLICATE_ACKED", duplicate = true)
            return WatchIngestResult.Duplicate(envelope.entityId)
        }

        val payload = try {
            JSONObject(envelope.payloadJson)
        } catch (e: Exception) {
            Log.w(TAG, "Malformed watch payload JSON for ${envelope.entityId}", e)
            return WatchIngestResult.Rejected("Malformed JSON payload")
        }

        val saved = when (envelope.entityType) {
            WearSyncProtocol.ENTITY_HEART_RATE -> ingestHeartRate(userId, envelope, payload)
            WearSyncProtocol.ENTITY_STEPS -> ingestSteps(userId, envelope, payload)
            WearSyncProtocol.ENTITY_EXERCISE -> ingestExercise(userId, envelope, payload)
            WearSyncProtocol.ENTITY_HYDRATION -> ingestHydration(userId, envelope, payload)
            else -> false
        }

        if (!saved) {
            return WatchIngestResult.Rejected("Unsupported or invalid watch record: ${envelope.entityType}")
        }

        queueManager.markInboundRecordProcessed(envelope.entityType, envelope.entityId)
        statusManager.updateCounts(
            receivedFromWatch = queueManager.receivedWatchCount.value
        )

        val shouldUploadNow = isAuthorizedCloudUser && isInternetAvailable()
        if (shouldUploadNow) {
            triggerCloudUpload(userId)
        }

        sendAck(
            sourceNodeId = sourceNodeId,
            envelope = envelope,
            status = if (shouldUploadNow) "STORED_AND_QUEUED_CLOUD" else "STORED_LOCALLY",
            duplicate = false
        )
        statusManager.recordWatchAck(
            message = "Synced ${envelope.entityType.lowercase()} from watch"
        )
        return WatchIngestResult.Stored(
            entityId = envelope.entityId,
            queuedForCloud = shouldUploadNow
        )
    }

    private suspend fun ingestHeartRate(
        userId: String,
        envelope: WatchHealthEnvelope,
        payload: JSONObject
    ): Boolean {
        val bpm = payload.optDouble("bpm", Double.NaN)
        if (bpm.isNaN() || bpm !in 20.0..260.0) return false
        val accuracy = payload.optString("accuracy").ifBlank { "UNKNOWN" }
        val note = "Wear OS · accuracy: $accuracy".take(200)
        val ts = envelope.originalTimestampMillis

        heartRateRepo.saveHeartRateLocally(
            id = envelope.entityId,
            userId = userId,
            bpm = bpm,
            contextTag = accuracy,
            note = note,
            source = DataSource.WEAR_OS.name,
            recordedAtMillis = ts
        )
        localDb.healthMetricDao().upsert(
            HealthMetricEntity(
                id = envelope.entityId,
                userId = userId,
                metricType = HealthMetricType.HEART_RATE.name,
                value = bpm,
                secondaryValue = null,
                unit = HealthMetricType.HEART_RATE.unitLabel,
                note = note,
                source = DataSource.WEAR_OS.name,
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = ts
            )
        )
        return true
    }

    private suspend fun ingestSteps(
        userId: String,
        envelope: WatchHealthEnvelope,
        payload: JSONObject
    ): Boolean {
        val steps = payload.optLong("steps", -1L)
        if (steps < 0L || steps > 250_000L) return false
        val dayKey = payload.optString("dayKey").ifBlank { "today" }
        val title = "Daily Steps ($dayKey)"
        val ts = envelope.originalTimestampMillis

        activityRepo.saveActivityLocally(
            id = envelope.entityId,
            userId = userId,
            title = title,
            activityType = ActivityType.WALKING.name,
            durationMinutes = 1,
            steps = steps.toInt(),
            distanceKm = null,
            caloriesBurned = null,
            source = DataSource.WEAR_OS.name,
            note = "Synced from Wear OS Health Services",
            recordedAtMillis = ts
        )
        localDb.activityLogDao().upsert(
            ActivityLogEntity(
                id = envelope.entityId,
                userId = userId,
                title = title,
                activityType = ActivityType.WALKING.name,
                durationMinutes = 1,
                steps = steps.toInt(),
                distanceKm = null,
                caloriesBurned = null,
                source = DataSource.WEAR_OS.name,
                note = "Synced from Wear OS Health Services",
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = ts
            )
        )
        return true
    }

    private suspend fun ingestExercise(
        userId: String,
        envelope: WatchHealthEnvelope,
        payload: JSONObject
    ): Boolean {
        val typeName = payload.optString("exerciseTypeName", "Workout").trim().take(50)
        val durationSec = payload.optLong("durationSeconds", 0L)
        if (durationSec <= 0L) return false
        val durationMin = max(1, (durationSec / 60.0).roundToInt())
        val mappedType = when (typeName.lowercase()) {
            "walking", "hiking" -> ActivityType.WALKING
            "running" -> ActivityType.RUNNING
            "cycling", "biking" -> ActivityType.CYCLING
            "strength" -> ActivityType.STRENGTH
            "yoga" -> ActivityType.YOGA
            else -> ActivityType.OTHER
        }
        val distanceKm = if (payload.has("distanceMeters") && !payload.isNull("distanceMeters")) {
            payload.optDouble("distanceMeters") / 1000.0
        } else null
        val calories = if (payload.has("activeCalories") && !payload.isNull("activeCalories")) {
            payload.optDouble("activeCalories")
        } else null
        val avgHr = if (payload.has("avgHeartRateBpm") && !payload.isNull("avgHeartRateBpm")) {
            payload.optInt("avgHeartRateBpm")
        } else null
        val note = buildString {
            append("Wear OS workout")
            if (avgHr != null) append(" · avg $avgHr bpm")
        }.take(200)
        val ts = envelope.originalTimestampMillis

        activityRepo.saveActivityLocally(
            id = envelope.entityId,
            userId = userId,
            title = typeName,
            activityType = mappedType.name,
            durationMinutes = durationMin,
            steps = null,
            distanceKm = distanceKm,
            caloriesBurned = calories,
            source = DataSource.WEAR_OS.name,
            note = note,
            recordedAtMillis = ts
        )
        localDb.activityLogDao().upsert(
            ActivityLogEntity(
                id = envelope.entityId,
                userId = userId,
                title = typeName,
                activityType = mappedType.name,
                durationMinutes = durationMin,
                steps = null,
                distanceKm = distanceKm,
                caloriesBurned = calories,
                source = DataSource.WEAR_OS.name,
                note = note,
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = ts
            )
        )
        return true
    }

    private suspend fun ingestHydration(
        userId: String,
        envelope: WatchHealthEnvelope,
        payload: JSONObject
    ): Boolean {
        if (envelope.operation == WearSyncProtocol.OP_DELETE) {
            waterRepo.markDeletedLocally(userId, envelope.entityId)
            return true
        }
        val amountMl = payload.optDouble("amountMl", Double.NaN)
        if (amountMl.isNaN() || amountMl !in 1.0..10_000.0) return false
        val title = "Water (Watch)"
        val ts = envelope.originalTimestampMillis

        waterRepo.saveWaterLocally(
            id = envelope.entityId,
            userId = userId,
            title = title,
            amountMl = amountMl,
            note = "Logged on Wear OS",
            recordedAtMillis = ts
        )
        localDb.nutritionLogDao().upsert(
            NutritionLogEntity(
                id = envelope.entityId,
                userId = userId,
                title = title,
                mealType = MealType.WATER.name,
                calories = 0.0,
                waterMl = amountMl,
                note = "Logged on Wear OS",
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = ts
            )
        )
        return true
    }

    private suspend fun sendAck(
        sourceNodeId: String?,
        envelope: WatchHealthEnvelope,
        status: String,
        duplicate: Boolean
    ) {
        if (sourceNodeId.isNullOrBlank()) return
        val ack = SyncAckPayload(
            queueId = envelope.queueId,
            entityType = envelope.entityType,
            entityId = envelope.entityId,
            status = status,
            duplicate = duplicate
        )
        transport.sendMessage(
            nodeId = sourceNodeId,
            path = WearSyncProtocol.PATH_SYNC_ACK,
            payloadBytes = ack.toJson().toByteArray(Charsets.UTF_8)
        )
    }

    companion object {
        private const val TAG = "WatchToPhoneRepo"
    }
}
