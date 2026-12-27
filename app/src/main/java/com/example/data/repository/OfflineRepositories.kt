package com.example.data.repository

import android.os.Build
import com.example.BuildConfig
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.ActivitySessionEntity
import com.example.data.local.entity.DeviceInfoEntity
import com.example.data.local.entity.FoodEntryEntity
import com.example.data.local.entity.HeartRateRecordEntity
import com.example.data.local.entity.SleepSessionEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncOperation
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.SyncStatus
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.local.entity.WaterEntryEntity
import com.example.data.sync.SyncBackoffPolicy
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.util.UUID

class SyncQueueRepository(private val db: LifeSyncDatabase) {
    private val dao = db.syncQueueDao()

    fun observeQueue(userId: String): Flow<List<SyncQueueEntity>> = dao.observeByUser(userId)

    fun observePendingCount(userId: String): Flow<Int> = dao.observeTotalPendingCount(userId)

    fun observeFailedCount(userId: String): Flow<Int> = dao.observeFailedCount(userId)

    fun observeLastError(userId: String): Flow<String?> = dao.observeLastError(userId)

    suspend fun enqueue(
        entityType: String,
        entityId: String,
        operation: String,
        userId: String,
        payloadJson: String,
        originalTimestampMillis: Long
    ): SyncQueueEntity {
        // Reuse existing queueId for the same (entityType, entityId) to prevent duplicate jobs
        val existing = dao.getByEntity(entityType, entityId)
        val item = SyncQueueEntity(
            queueId = existing?.queueId ?: UUID.randomUUID().toString(),
            entityType = entityType,
            entityId = entityId,
            operation = operation,
            userId = userId,
            payloadJson = payloadJson,
            status = SyncStatus.PENDING,
            retryCount = 0,
            maxRetries = SyncBackoffPolicy.DEFAULT_MAX_RETRIES,
            lastError = null,
            originalTimestampMillis = existing?.originalTimestampMillis ?: originalTimestampMillis,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
            nextRetryAtMillis = 0L
        )
        dao.upsert(item)
        return item
    }

    suspend fun getEligibleJobs(userId: String, nowMillis: Long = System.currentTimeMillis()): List<SyncQueueEntity> =
        dao.getEligibleJobs(userId, nowMillis)

    suspend fun getAllForUser(userId: String): List<SyncQueueEntity> = dao.getAllForUser(userId)

    suspend fun markInProgress(queueId: String) = dao.updateStatus(queueId, SyncStatus.IN_PROGRESS)

    suspend fun markFailed(
        job: SyncQueueEntity,
        errorMessage: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val nextRetryCount = job.retryCount + 1
        val nextRetryAt = SyncBackoffPolicy.computeNextRetryAtMillis(nowMillis, nextRetryCount)
        dao.markFailed(
            queueId = job.queueId,
            retryCount = nextRetryCount,
            error = errorMessage?.take(240),
            nextRetryAtMillis = nextRetryAt
        )
    }

    suspend fun markCompleted(queueId: String) = dao.deleteByQueueId(queueId)

    suspend fun resetFailedForUser(userId: String) = dao.resetFailedForUser(userId)

    suspend fun reassignUser(oldUserId: String, newUserId: String) = dao.reassignUser(oldUserId, newUserId)
}

class FoodRepository(
    private val db: LifeSyncDatabase,
    private val syncQueue: SyncQueueRepository
) {
    private val dao = db.foodEntryDao()

    fun observeFoodEntries(userId: String): Flow<List<FoodEntryEntity>> = dao.observeByUser(userId)

    suspend fun saveFoodLocally(
        id: String = UUID.randomUUID().toString(),
        userId: String,
        title: String,
        mealType: String,
        calories: Double,
        proteinGrams: Double?,
        carbsGrams: Double?,
        fatGrams: Double?,
        fiberGrams: Double? = null,
        servingSize: String? = null,
        note: String?,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): FoodEntryEntity {
        val now = System.currentTimeMillis()
        val entry = FoodEntryEntity(
            id = id,
            userId = userId,
            title = title.trim(),
            mealType = mealType,
            calories = calories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            fiberGrams = fiberGrams,
            servingSize = servingSize?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
            syncStatus = SyncStatus.PENDING,
            recordedAtMillis = recordedAtMillis,
            updatedAtMillis = now,
            deletedLocally = false
        )
        dao.upsert(entry)
        val payload = JSONObject().apply {
            put("title", entry.title)
            put("mealType", entry.mealType)
            put("calories", entry.calories)
            if (entry.proteinGrams != null) put("proteinGrams", entry.proteinGrams)
            if (entry.carbsGrams != null) put("carbsGrams", entry.carbsGrams)
            if (entry.fatGrams != null) put("fatGrams", entry.fatGrams)
            if (entry.fiberGrams != null) put("fiberGrams", entry.fiberGrams)
            if (entry.servingSize != null) put("servingSize", entry.servingSize)
            if (entry.note != null) put("note", entry.note)
            put("recordedAtMillis", entry.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = SyncEntityType.FOOD,
            entityId = entry.id,
            operation = SyncOperation.UPSERT,
            userId = userId,
            payloadJson = payload,
            originalTimestampMillis = entry.recordedAtMillis
        )
        return entry
    }

    suspend fun markDeletedLocally(userId: String, id: String) {
        val existing = dao.getById(id) ?: return
        // Preserve tombstone locally until cloud confirms deletion
        dao.markDeletedLocally(userId, id)
        syncQueue.enqueue(
            entityType = SyncEntityType.FOOD,
            entityId = id,
            operation = SyncOperation.DELETE,
            userId = userId,
            payloadJson = "{}",
            originalTimestampMillis = existing.recordedAtMillis
        )
    }

    suspend fun updateSyncStatus(id: String, status: String) = dao.updateSyncStatus(id, status)

    suspend fun purgeConfirmedDelete(id: String) = dao.purgeConfirmedDelete(id)

    suspend fun reassignUser(oldUserId: String, newUserId: String) = dao.reassignUser(oldUserId, newUserId)
}

class WaterRepository(
    private val db: LifeSyncDatabase,
    private val syncQueue: SyncQueueRepository
) {
    private val dao = db.waterEntryDao()

    fun observeWaterEntries(userId: String): Flow<List<WaterEntryEntity>> = dao.observeByUser(userId)

    suspend fun saveWaterLocally(
        id: String = UUID.randomUUID().toString(),
        userId: String,
        title: String,
        amountMl: Double,
        note: String?,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): WaterEntryEntity {
        val now = System.currentTimeMillis()
        val entry = WaterEntryEntity(
            id = id,
            userId = userId,
            title = title.trim(),
            amountMl = amountMl,
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
            syncStatus = SyncStatus.PENDING,
            recordedAtMillis = recordedAtMillis,
            updatedAtMillis = now,
            deletedLocally = false
        )
        dao.upsert(entry)
        val payload = JSONObject().apply {
            put("title", entry.title)
            put("amountMl", entry.amountMl)
            if (entry.note != null) put("note", entry.note)
            put("recordedAtMillis", entry.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = SyncEntityType.WATER,
            entityId = entry.id,
            operation = SyncOperation.UPSERT,
            userId = userId,
            payloadJson = payload,
            originalTimestampMillis = entry.recordedAtMillis
        )
        return entry
    }

    suspend fun markDeletedLocally(userId: String, id: String) {
        val existing = dao.getById(id) ?: return
        dao.markDeletedLocally(userId, id)
        syncQueue.enqueue(
            entityType = SyncEntityType.WATER,
            entityId = id,
            operation = SyncOperation.DELETE,
            userId = userId,
            payloadJson = "{}",
            originalTimestampMillis = existing.recordedAtMillis
        )
    }

    suspend fun updateSyncStatus(id: String, status: String) = dao.updateSyncStatus(id, status)

    suspend fun purgeConfirmedDelete(id: String) = dao.purgeConfirmedDelete(id)

    suspend fun reassignUser(oldUserId: String, newUserId: String) = dao.reassignUser(oldUserId, newUserId)
}

class SleepRepository(
    private val db: LifeSyncDatabase,
    private val syncQueue: SyncQueueRepository
) {
    private val dao = db.sleepSessionDao()

    fun observeSleepSessions(userId: String): Flow<List<SleepSessionEntity>> = dao.observeByUser(userId)

    suspend fun saveSleepLocally(
        id: String = UUID.randomUUID().toString(),
        userId: String,
        durationHours: Double,
        qualityScore: Int? = null,
        note: String? = null,
        source: String = "PHONE_MANUAL",
        recordedAtMillis: Long = System.currentTimeMillis()
    ): SleepSessionEntity {
        val now = System.currentTimeMillis()
        val session = SleepSessionEntity(
            id = id,
            userId = userId,
            durationHours = durationHours,
            qualityScore = qualityScore,
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
            source = source,
            syncStatus = SyncStatus.PENDING,
            recordedAtMillis = recordedAtMillis,
            updatedAtMillis = now,
            deletedLocally = false
        )
        dao.upsert(session)
        val payload = JSONObject().apply {
            put("metricType", "SLEEP_HOURS")
            put("value", session.durationHours)
            if (session.qualityScore != null) put("qualityScore", session.qualityScore)
            put("source", session.source)
            if (session.note != null) put("note", session.note)
            put("recordedAtMillis", session.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = SyncEntityType.SLEEP,
            entityId = session.id,
            operation = SyncOperation.UPSERT,
            userId = userId,
            payloadJson = payload,
            originalTimestampMillis = session.recordedAtMillis
        )
        return session
    }

    suspend fun markDeletedLocally(userId: String, id: String) {
        val existing = dao.getById(id) ?: return
        dao.markDeletedLocally(userId, id)
        syncQueue.enqueue(
            entityType = SyncEntityType.SLEEP,
            entityId = id,
            operation = SyncOperation.DELETE,
            userId = userId,
            payloadJson = "{}",
            originalTimestampMillis = existing.recordedAtMillis
        )
    }

    suspend fun updateSyncStatus(id: String, status: String) = dao.updateSyncStatus(id, status)

    suspend fun purgeConfirmedDelete(id: String) = dao.purgeConfirmedDelete(id)

    suspend fun reassignUser(oldUserId: String, newUserId: String) = dao.reassignUser(oldUserId, newUserId)
}

class HeartRateRepository(
    private val db: LifeSyncDatabase,
    private val syncQueue: SyncQueueRepository
) {
    private val dao = db.heartRateRecordDao()

    fun observeHeartRateRecords(userId: String): Flow<List<HeartRateRecordEntity>> = dao.observeByUser(userId)

    suspend fun saveHeartRateLocally(
        id: String = UUID.randomUUID().toString(),
        userId: String,
        bpm: Double,
        contextTag: String? = null,
        note: String? = null,
        source: String = "PHONE_MANUAL",
        recordedAtMillis: Long = System.currentTimeMillis()
    ): HeartRateRecordEntity {
        val now = System.currentTimeMillis()
        val record = HeartRateRecordEntity(
            id = id,
            userId = userId,
            bpm = bpm,
            contextTag = contextTag,
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
            source = source,
            syncStatus = SyncStatus.PENDING,
            recordedAtMillis = recordedAtMillis,
            updatedAtMillis = now,
            deletedLocally = false
        )
        dao.upsert(record)
        val payload = JSONObject().apply {
            put("metricType", "HEART_RATE")
            put("value", record.bpm)
            put("source", record.source)
            if (record.note != null) put("note", record.note)
            put("recordedAtMillis", record.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = SyncEntityType.HEART_RATE,
            entityId = record.id,
            operation = SyncOperation.UPSERT,
            userId = userId,
            payloadJson = payload,
            originalTimestampMillis = record.recordedAtMillis
        )
        return record
    }

    suspend fun markDeletedLocally(userId: String, id: String) {
        val existing = dao.getById(id) ?: return
        dao.markDeletedLocally(userId, id)
        syncQueue.enqueue(
            entityType = SyncEntityType.HEART_RATE,
            entityId = id,
            operation = SyncOperation.DELETE,
            userId = userId,
            payloadJson = "{}",
            originalTimestampMillis = existing.recordedAtMillis
        )
    }

    suspend fun updateSyncStatus(id: String, status: String) = dao.updateSyncStatus(id, status)

    suspend fun purgeConfirmedDelete(id: String) = dao.purgeConfirmedDelete(id)

    suspend fun reassignUser(oldUserId: String, newUserId: String) = dao.reassignUser(oldUserId, newUserId)
}

class ActivityRepository(
    private val db: LifeSyncDatabase,
    private val syncQueue: SyncQueueRepository
) {
    private val dao = db.activitySessionDao()

    fun observeActivitySessions(userId: String): Flow<List<ActivitySessionEntity>> = dao.observeByUser(userId)

    suspend fun saveActivityLocally(
        id: String = UUID.randomUUID().toString(),
        userId: String,
        title: String,
        activityType: String,
        durationMinutes: Int,
        steps: Int? = null,
        distanceKm: Double? = null,
        caloriesBurned: Double? = null,
        source: String = "PHONE_MANUAL",
        note: String? = null,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): ActivitySessionEntity {
        val now = System.currentTimeMillis()
        val session = ActivitySessionEntity(
            id = id,
            userId = userId,
            title = title.trim(),
            activityType = activityType,
            durationMinutes = durationMinutes,
            steps = steps,
            distanceKm = distanceKm,
            caloriesBurned = caloriesBurned,
            source = source,
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
            syncStatus = SyncStatus.PENDING,
            recordedAtMillis = recordedAtMillis,
            updatedAtMillis = now,
            deletedLocally = false
        )
        dao.upsert(session)
        val payload = JSONObject().apply {
            put("title", session.title)
            put("activityType", session.activityType)
            put("durationMinutes", session.durationMinutes)
            if (session.steps != null) put("steps", session.steps)
            if (session.distanceKm != null) put("distanceKm", session.distanceKm)
            if (session.caloriesBurned != null) put("caloriesBurned", session.caloriesBurned)
            put("source", session.source)
            if (session.note != null) put("note", session.note)
            put("recordedAtMillis", session.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = SyncEntityType.ACTIVITY,
            entityId = session.id,
            operation = SyncOperation.UPSERT,
            userId = userId,
            payloadJson = payload,
            originalTimestampMillis = session.recordedAtMillis
        )
        return session
    }

    suspend fun markDeletedLocally(userId: String, id: String) {
        val existing = dao.getById(id) ?: return
        dao.markDeletedLocally(userId, id)
        syncQueue.enqueue(
            entityType = SyncEntityType.ACTIVITY,
            entityId = id,
            operation = SyncOperation.DELETE,
            userId = userId,
            payloadJson = "{}",
            originalTimestampMillis = existing.recordedAtMillis
        )
    }

    suspend fun updateSyncStatus(id: String, status: String) = dao.updateSyncStatus(id, status)

    suspend fun purgeConfirmedDelete(id: String) = dao.purgeConfirmedDelete(id)

    suspend fun reassignUser(oldUserId: String, newUserId: String) = dao.reassignUser(oldUserId, newUserId)
}

class UserSettingsRepository(
    private val db: LifeSyncDatabase,
    private val syncQueue: SyncQueueRepository
) {
    private val dao = db.userSettingsDao()

    fun observeSettings(userId: String): Flow<UserSettingsEntity?> = dao.observeByUser(userId)

    suspend fun saveSettingsLocally(
        userId: String,
        displayName: String,
        preferredLanguage: AppLanguage,
        themeMode: ThemeMode,
        unitSystem: UnitSystem,
        enqueueSync: Boolean
    ): UserSettingsEntity {
        val now = System.currentTimeMillis()
        val settings = UserSettingsEntity(
            userId = userId,
            displayName = displayName.trim().take(50),
            preferredLanguage = preferredLanguage.tag,
            themeMode = themeMode.name,
            unitSystem = unitSystem.name,
            syncStatus = if (enqueueSync) SyncStatus.PENDING else SyncStatus.SYNCED,
            updatedAtMillis = now
        )
        dao.upsert(settings)
        if (enqueueSync) {
            val payload = JSONObject().apply {
                put("displayName", settings.displayName)
                put("preferredLanguage", settings.preferredLanguage)
                put("themeMode", settings.themeMode)
                put("unitSystem", settings.unitSystem)
            }.toString()
            syncQueue.enqueue(
                entityType = SyncEntityType.USER_SETTINGS,
                entityId = userId,
                operation = SyncOperation.UPSERT,
                userId = userId,
                payloadJson = payload,
                originalTimestampMillis = now
            )
        }
        return settings
    }

    suspend fun updateSyncStatus(userId: String, status: String) = dao.updateSyncStatus(userId, status)
}

class DeviceInfoRepository(private val db: LifeSyncDatabase) {
    private val dao = db.deviceInfoDao()

    fun observeDevices(userId: String): Flow<List<DeviceInfoEntity>> = dao.observeByUser(userId)

    suspend fun captureCurrentDevice(userId: String): DeviceInfoEntity {
        val manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
        val model = Build.MODEL.orEmpty().ifBlank { "Device" }
        val osVersion = "Android ${Build.VERSION.RELEASE}"
        val appVersion = BuildConfig.VERSION_NAME
        val deviceId = "${Build.MANUFACTURER}_${Build.MODEL}_${Build.ID}".replace(" ", "_")
        val entity = DeviceInfoEntity(
            deviceId = deviceId,
            userId = userId,
            manufacturer = manufacturer,
            model = model,
            osVersion = osVersion,
            appVersion = appVersion,
            deviceType = "PHONE",
            lastActiveAtMillis = System.currentTimeMillis()
        )
        dao.upsert(entity)
        return entity
    }
}
