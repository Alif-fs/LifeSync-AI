package com.example.wear.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

object WearDayKey {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    fun today(): String = LocalDate.now().format(formatter)
}

class WearSyncQueueRepository(private val db: WearDatabase) {
    private val dao = db.syncQueueDao()

    fun observeAll(): Flow<List<WearSyncQueueEntity>> = dao.observeAll()
    fun observePendingCount(): Flow<Int> = dao.observePendingCount()
    fun observeFailedCount(): Flow<Int> = dao.observeFailedCount()
    fun observeLastError(): Flow<String?> = dao.observeLastError()

    /**
     * Enqueues or updates a sync job uniquely keyed by (entityType, entityId) to prevent duplicates.
     * Original timestamp and queue UUID are preserved across retries and re-enqueues.
     */
    suspend fun enqueue(
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String,
        originalTimestampMillis: Long
    ): WearSyncQueueEntity {
        val existing = dao.getByEntity(entityType, entityId)
        val job = WearSyncQueueEntity(
            queueId = existing?.queueId ?: UUID.randomUUID().toString(),
            entityType = entityType,
            entityId = entityId,
            operation = operation,
            payloadJson = payloadJson,
            status = WearSyncStatus.PENDING,
            retryCount = 0,
            maxRetries = WearSyncBackoffPolicy.DEFAULT_MAX_RETRIES,
            lastError = null,
            originalTimestampMillis = existing?.originalTimestampMillis ?: originalTimestampMillis,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
            nextRetryAtMillis = 0L
        )
        dao.upsert(job)
        return job
    }

    suspend fun getEligibleJobs(nowMillis: Long = System.currentTimeMillis()): List<WearSyncQueueEntity> =
        dao.getEligibleJobs(nowMillis)

    suspend fun getAll(): List<WearSyncQueueEntity> = dao.getAll()

    suspend fun markInProgress(queueId: String) = dao.updateStatus(queueId, WearSyncStatus.IN_PROGRESS)

    suspend fun markFailed(
        job: WearSyncQueueEntity,
        error: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val nextRetry = job.retryCount + 1
        dao.markFailed(
            queueId = job.queueId,
            retryCount = nextRetry,
            error = error?.take(200),
            nextRetryAtMillis = WearSyncBackoffPolicy.computeNextRetryAtMillis(nowMillis, nextRetry)
        )
    }

    suspend fun markCompleted(job: WearSyncQueueEntity) {
        when (job.entityType) {
            WearSyncEntityType.HEART_RATE -> db.heartRateDao().updateSyncStatus(job.entityId, WearSyncStatus.SYNCED)
            WearSyncEntityType.STEPS -> db.stepsDao().updateSyncStatus(job.entityId, WearSyncStatus.SYNCED)
            WearSyncEntityType.EXERCISE -> db.exerciseDao().updateSyncStatus(job.entityId, WearSyncStatus.SYNCED)
            WearSyncEntityType.HYDRATION -> db.hydrationDao().updateSyncStatus(job.entityId, WearSyncStatus.SYNCED)
        }
        dao.deleteByQueueId(job.queueId)
    }

    suspend fun markCompletedByAck(
        queueId: String?,
        entityType: String?,
        entityId: String?
    ): Boolean {
        val job = when {
            !queueId.isNullOrBlank() -> dao.getByQueueId(queueId)
            else -> null
        } ?: if (!entityType.isNullOrBlank() && !entityId.isNullOrBlank()) {
            dao.getByEntity(entityType.uppercase(), entityId)
        } else null
        return if (job != null) {
            markCompleted(job)
            true
        } else {
            false
        }
    }

    suspend fun resetFailed() = dao.resetFailed()
}

class WearHealthLocalRepository(
    private val db: WearDatabase,
    private val syncQueue: WearSyncQueueRepository
) {
    fun observeRecentHeartRates(): Flow<List<WearHeartRateEntity>> = db.heartRateDao().observeRecent()
    fun observeLatestHeartRate(): Flow<WearHeartRateEntity?> = db.heartRateDao().observeLatest()
    fun observeTodaySteps(dayKey: String = WearDayKey.today()): Flow<WearStepRecordEntity?> =
        db.stepsDao().observeForDay(dayKey)
    fun observeStepHistory(): Flow<List<WearStepRecordEntity>> = db.stepsDao().observeHistory()
    fun observeRecentExercises(): Flow<List<WearExerciseSessionEntity>> = db.exerciseDao().observeRecent()
    fun observeLatestSleep(): Flow<WearSleepSummaryEntity?> = db.sleepDao().observeLatest()
    fun observeRecentSleep(): Flow<List<WearSleepSummaryEntity>> = db.sleepDao().observeRecent()
    fun observeTodayHydrationEntries(dayKey: String = WearDayKey.today()): Flow<List<WearHydrationEntryEntity>> =
        db.hydrationDao().observeTodayEntries(dayKey)
    fun observeTodayHydrationMl(dayKey: String = WearDayKey.today()): Flow<Int> =
        db.hydrationDao().observeTodayTotalMl(dayKey)

    suspend fun saveHeartRate(
        bpm: Int,
        accuracy: String,
        source: String,
        recordedAtMillis: Long = System.currentTimeMillis(),
        id: String = UUID.randomUUID().toString()
    ): WearHeartRateEntity {
        val entity = WearHeartRateEntity(
            id = id,
            bpm = bpm,
            accuracy = accuracy,
            source = source,
            recordedAtMillis = recordedAtMillis,
            syncStatus = WearSyncStatus.PENDING
        )
        db.heartRateDao().upsert(entity)
        val payload = JSONObject().apply {
            put("id", entity.id)
            put("bpm", entity.bpm)
            put("accuracy", entity.accuracy)
            put("source", entity.source)
            put("recordedAtMillis", entity.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = WearSyncEntityType.HEART_RATE,
            entityId = entity.id,
            operation = WearSyncOperation.UPSERT,
            payloadJson = payload,
            originalTimestampMillis = entity.recordedAtMillis
        )
        return entity
    }

    suspend fun saveDailySteps(
        steps: Long,
        windowStartMillis: Long,
        windowEndMillis: Long,
        source: String,
        dayKey: String = WearDayKey.today(),
        recordedAtMillis: Long = System.currentTimeMillis()
    ): WearStepRecordEntity {
        val existing = db.stepsDao().getForDay(dayKey)
        val stableId = existing?.id ?: "steps-$dayKey"
        val entity = WearStepRecordEntity(
            id = stableId,
            dayKey = dayKey,
            steps = steps.coerceAtLeast(0L),
            windowStartMillis = windowStartMillis,
            windowEndMillis = windowEndMillis,
            source = source,
            recordedAtMillis = recordedAtMillis,
            syncStatus = WearSyncStatus.PENDING
        )
        db.stepsDao().upsert(entity)
        val payload = JSONObject().apply {
            put("id", entity.id)
            put("dayKey", entity.dayKey)
            put("steps", entity.steps)
            put("windowStartMillis", entity.windowStartMillis)
            put("windowEndMillis", entity.windowEndMillis)
            put("source", entity.source)
            put("recordedAtMillis", entity.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = WearSyncEntityType.STEPS,
            entityId = entity.id,
            operation = WearSyncOperation.UPSERT,
            payloadJson = payload,
            originalTimestampMillis = existing?.recordedAtMillis ?: entity.recordedAtMillis
        )
        return entity
    }

    suspend fun saveExerciseSession(
        exerciseTypeName: String,
        startMillis: Long,
        endMillis: Long,
        durationSeconds: Long,
        activeCalories: Double?,
        distanceMeters: Double?,
        avgHeartRateBpm: Int?,
        maxHeartRateBpm: Int?,
        source: String,
        id: String = UUID.randomUUID().toString()
    ): WearExerciseSessionEntity {
        val entity = WearExerciseSessionEntity(
            id = id,
            exerciseTypeName = exerciseTypeName,
            startMillis = startMillis,
            endMillis = endMillis,
            durationSeconds = durationSeconds.coerceAtLeast(0L),
            activeCalories = activeCalories,
            distanceMeters = distanceMeters,
            avgHeartRateBpm = avgHeartRateBpm,
            maxHeartRateBpm = maxHeartRateBpm,
            source = source,
            syncStatus = WearSyncStatus.PENDING
        )
        db.exerciseDao().upsert(entity)
        val payload = JSONObject().apply {
            put("id", entity.id)
            put("exerciseTypeName", entity.exerciseTypeName)
            put("startMillis", entity.startMillis)
            put("endMillis", entity.endMillis)
            put("durationSeconds", entity.durationSeconds)
            if (entity.activeCalories != null) put("activeCalories", entity.activeCalories)
            if (entity.distanceMeters != null) put("distanceMeters", entity.distanceMeters)
            if (entity.avgHeartRateBpm != null) put("avgHeartRateBpm", entity.avgHeartRateBpm)
            if (entity.maxHeartRateBpm != null) put("maxHeartRateBpm", entity.maxHeartRateBpm)
            put("source", entity.source)
        }.toString()
        syncQueue.enqueue(
            entityType = WearSyncEntityType.EXERCISE,
            entityId = entity.id,
            operation = WearSyncOperation.UPSERT,
            payloadJson = payload,
            originalTimestampMillis = entity.startMillis
        )
        return entity
    }

    suspend fun upsertSleepSummaryFromSource(summary: WearSleepSummaryEntity) {
        db.sleepDao().upsert(summary)
    }

    suspend fun addHydrationEntry(
        amountMl: Int,
        dayKey: String = WearDayKey.today(),
        recordedAtMillis: Long = System.currentTimeMillis(),
        id: String = UUID.randomUUID().toString()
    ): WearHydrationEntryEntity {
        val entity = WearHydrationEntryEntity(
            id = id,
            dayKey = dayKey,
            amountMl = amountMl.coerceIn(1, 5000),
            recordedAtMillis = recordedAtMillis,
            deletedLocally = false,
            syncStatus = WearSyncStatus.PENDING
        )
        db.hydrationDao().upsert(entity)
        val payload = JSONObject().apply {
            put("id", entity.id)
            put("dayKey", entity.dayKey)
            put("amountMl", entity.amountMl)
            put("recordedAtMillis", entity.recordedAtMillis)
        }.toString()
        syncQueue.enqueue(
            entityType = WearSyncEntityType.HYDRATION,
            entityId = entity.id,
            operation = WearSyncOperation.UPSERT,
            payloadJson = payload,
            originalTimestampMillis = entity.recordedAtMillis
        )
        return entity
    }

    suspend fun deleteHydrationEntry(id: String) {
        val existing = db.hydrationDao().getById(id) ?: return
        db.hydrationDao().markDeletedLocally(id, WearSyncStatus.PENDING)
        val payload = JSONObject().apply {
            put("id", id)
            put("dayKey", existing.dayKey)
            put("deleted", true)
        }.toString()
        syncQueue.enqueue(
            entityType = WearSyncEntityType.HYDRATION,
            entityId = id,
            operation = WearSyncOperation.DELETE,
            payloadJson = payload,
            originalTimestampMillis = existing.recordedAtMillis
        )
    }
}

class WearPreferencesRepository(private val db: WearDatabase) {
    private val dao = db.settingsDao()

    fun observe(): Flow<WearSettingsEntity> = dao.observe().map { it ?: WearSettingsEntity() }

    suspend fun get(): WearSettingsEntity = dao.get() ?: WearSettingsEntity()

    suspend fun setDarkTheme(enabled: Boolean) {
        dao.upsert(get().copy(darkThemeEnabled = enabled))
    }

    suspend fun setPassiveTracking(enabled: Boolean) {
        dao.upsert(get().copy(passiveTrackingEnabled = enabled))
    }

    suspend fun updateSyncMetadata(lastSyncedAtMillis: Long?, nodeId: String?, nodeName: String?) {
        val current = get()
        dao.upsert(
            current.copy(
                lastSyncedAtMillis = lastSyncedAtMillis ?: current.lastSyncedAtMillis,
                lastPhoneNodeId = nodeId,
                lastPhoneNodeName = nodeName
            )
        )
    }

    suspend fun applyRemoteSettings(
        darkThemeEnabled: Boolean?,
        dailyStepGoal: Long?,
        dailyWaterGoalMl: Int?
    ) {
        val current = get()
        dao.upsert(
            current.copy(
                darkThemeEnabled = darkThemeEnabled ?: current.darkThemeEnabled,
                dailyStepGoal = dailyStepGoal?.coerceIn(500L, 100_000L) ?: current.dailyStepGoal,
                dailyWaterGoalMl = dailyWaterGoalMl?.coerceIn(250, 10_000) ?: current.dailyWaterGoalMl
            )
        )
    }
}
