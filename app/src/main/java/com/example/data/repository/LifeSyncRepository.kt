package com.example.data.repository

import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.AiMessageEntity
import com.example.data.local.entity.DeviceInfoEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncOperation
import com.example.data.local.entity.SyncStatus
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.example.data.remote.UserProfileDto
import com.example.data.sync.SyncScheduler
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.Date
import java.util.UUID

const val LOCAL_GUEST_UID = "local_guest"

data class SyncStatusSummary(
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val lastError: String? = null,
    val device: DeviceInfoEntity? = null
)

class LifeSyncRepository(
    private val localDb: LifeSyncDatabase,
    private val remote: FirestoreRepository,
    private val syncScheduler: SyncScheduler? = null
) {
    val syncQueueRepository = SyncQueueRepository(localDb)
    val foodRepository = FoodRepository(localDb, syncQueueRepository)
    val waterRepository = WaterRepository(localDb, syncQueueRepository)
    val sleepRepository = SleepRepository(localDb, syncQueueRepository)
    val heartRateRepository = HeartRateRepository(localDb, syncQueueRepository)
    val activityRepository = ActivityRepository(localDb, syncQueueRepository)
    val userSettingsRepository = UserSettingsRepository(localDb, syncQueueRepository)
    val deviceInfoRepository = DeviceInfoRepository(localDb)

    fun observeUserProfile(uid: String, isGuest: Boolean): Flow<UserProfileDto?> {
        if (isGuest) return flowOf(null)
        return remote.observeUserProfile(uid)
    }

    suspend fun captureDeviceInfo(uid: String): DeviceInfoEntity {
        return deviceInfoRepository.captureCurrentDevice(uid)
    }

    fun observeSyncSummary(uid: String): Flow<SyncStatusSummary> {
        return combine(
            syncQueueRepository.observePendingCount(uid),
            syncQueueRepository.observeFailedCount(uid),
            syncQueueRepository.observeLastError(uid),
            deviceInfoRepository.observeDevices(uid)
        ) { pending, failed, lastError, devices ->
            SyncStatusSummary(
                pendingCount = pending,
                failedCount = failed,
                lastError = lastError,
                device = devices.firstOrNull()
            )
        }
    }

    fun observeHealthSyncStatusMap(uid: String): Flow<Map<String, String>> =
        localDb.healthMetricDao().observeByUser(uid).map { list ->
            list.associate { it.id to it.syncStatus }
        }

    fun observeNutritionSyncStatusMap(uid: String): Flow<Map<String, String>> =
        localDb.nutritionLogDao().observeByUser(uid).map { list ->
            list.associate { it.id to it.syncStatus }
        }

    fun observeActivitySyncStatusMap(uid: String): Flow<Map<String, String>> =
        localDb.activityLogDao().observeByUser(uid).map { list ->
            list.associate { it.id to it.syncStatus }
        }

    /**
     * Always observes local Room database first so cached health history is instantly
     * available offline and in airplane mode. Filters out items with pending DELETE tombstones.
     */
    fun observeHealthMetrics(uid: String, isGuest: Boolean): Flow<List<HealthMetricDto>> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        return combine(
            localDb.healthMetricDao().observeByUser(ownerUid),
            syncQueueRepository.observeQueue(ownerUid)
        ) { list, queue ->
            val deletedIds = queue
                .filter { it.operation == SyncOperation.DELETE }
                .mapTo(hashSetOf()) { it.entityId }
            list.filterNot { it.id in deletedIds }.map { it.toDto() }
        }
    }

    fun observeNutritionLogs(uid: String, isGuest: Boolean): Flow<List<NutritionLogDto>> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        return combine(
            localDb.nutritionLogDao().observeByUser(ownerUid),
            syncQueueRepository.observeQueue(ownerUid)
        ) { list, queue ->
            val deletedIds = queue
                .filter { it.operation == SyncOperation.DELETE }
                .mapTo(hashSetOf()) { it.entityId }
            list.filterNot { it.id in deletedIds }.map { it.toDto() }
        }
    }

    fun observeActivityLogs(uid: String, isGuest: Boolean): Flow<List<ActivityLogDto>> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        return combine(
            localDb.activityLogDao().observeByUser(ownerUid),
            syncQueueRepository.observeQueue(ownerUid)
        ) { list, queue ->
            val deletedIds = queue
                .filter { it.operation == SyncOperation.DELETE }
                .mapTo(hashSetOf()) { it.entityId }
            list.filterNot { it.id in deletedIds }.map { it.toDto() }
        }
    }

    /**
     * Background cloud-to-local mirror that safely updates Room cache without ever
     * overwriting or deleting unsynchronized (PENDING / FAILED) local entries.
     */
    suspend fun mirrorRemoteHealthMetrics(uid: String) {
        remote.observeHealthMetrics(uid)
            .catch { /* Keep local cached Room data visible on network failure */ }
            .collect { remoteList ->
                val unsyncedIds = localDb.healthMetricDao().getUnsyncedForUser(uid)
                    .mapTo(hashSetOf()) { it.id }
                val pendingDeleteIds = syncQueueRepository.getAllForUser(uid)
                    .filter { it.operation == SyncOperation.DELETE }
                    .mapTo(hashSetOf()) { it.entityId }

                val toCache = remoteList
                    .filterNot { it.id in unsyncedIds || it.id in pendingDeleteIds }
                    .map { dto ->
                        HealthMetricEntity(
                            id = dto.id,
                            userId = dto.userId,
                            metricType = dto.metricType,
                            value = dto.value,
                            secondaryValue = dto.secondaryValue,
                            unit = dto.unit,
                            note = dto.note,
                            source = dto.source,
                            syncStatus = SyncStatus.SYNCED,
                            recordedAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                localDb.healthMetricDao().deleteSyncedForUser(uid)
                if (toCache.isNotEmpty()) {
                    localDb.healthMetricDao().upsertAll(toCache)
                }
            }
    }

    suspend fun mirrorRemoteNutritionLogs(uid: String) {
        remote.observeNutritionLogs(uid)
            .catch { /* Keep local cached Room data visible on network failure */ }
            .collect { remoteList ->
                val unsyncedIds = localDb.nutritionLogDao().getUnsyncedForUser(uid)
                    .mapTo(hashSetOf()) { it.id }
                val pendingDeleteIds = syncQueueRepository.getAllForUser(uid)
                    .filter { it.operation == SyncOperation.DELETE }
                    .mapTo(hashSetOf()) { it.entityId }

                val toCache = remoteList
                    .filterNot { it.id in unsyncedIds || it.id in pendingDeleteIds }
                    .map { dto ->
                        NutritionLogEntity(
                            id = dto.id,
                            userId = dto.userId,
                            title = dto.title,
                            mealType = dto.mealType,
                            calories = dto.calories,
                            proteinGrams = dto.proteinGrams,
                            carbsGrams = dto.carbsGrams,
                            fatGrams = dto.fatGrams,
                            fiberGrams = dto.fiberGrams,
                            servingSize = dto.servingSize,
                            waterMl = dto.waterMl,
                            note = dto.note,
                            syncStatus = SyncStatus.SYNCED,
                            recordedAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                localDb.nutritionLogDao().deleteSyncedForUser(uid)
                if (toCache.isNotEmpty()) {
                    localDb.nutritionLogDao().upsertAll(toCache)
                }
            }
    }

    suspend fun mirrorRemoteActivityLogs(uid: String) {
        remote.observeActivityLogs(uid)
            .catch { /* Keep local cached Room data visible on network failure */ }
            .collect { remoteList ->
                val unsyncedIds = localDb.activityLogDao().getUnsyncedForUser(uid)
                    .mapTo(hashSetOf()) { it.id }
                val pendingDeleteIds = syncQueueRepository.getAllForUser(uid)
                    .filter { it.operation == SyncOperation.DELETE }
                    .mapTo(hashSetOf()) { it.entityId }

                val toCache = remoteList
                    .filterNot { it.id in unsyncedIds || it.id in pendingDeleteIds }
                    .map { dto ->
                        ActivityLogEntity(
                            id = dto.id,
                            userId = dto.userId,
                            title = dto.title,
                            activityType = dto.activityType,
                            durationMinutes = dto.durationMinutes,
                            steps = dto.steps,
                            distanceKm = dto.distanceKm,
                            caloriesBurned = dto.caloriesBurned,
                            source = dto.source,
                            note = dto.note,
                            syncStatus = SyncStatus.SYNCED,
                            recordedAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                localDb.activityLogDao().deleteSyncedForUser(uid)
                if (toCache.isNotEmpty()) {
                    localDb.activityLogDao().upsertAll(toCache)
                }
            }
    }

    fun observeCachedRecordCount(uid: String): Flow<Int> = combine(
        localDb.healthMetricDao().observeCount(uid),
        localDb.nutritionLogDao().observeCount(uid),
        localDb.activityLogDao().observeCount(uid)
    ) { health, nutrition, activity -> health + nutrition + activity }

    fun observeLocalGuestRecordCount(): Flow<Int> = observeCachedRecordCount(LOCAL_GUEST_UID)

    suspend fun updateProfilePreferences(
        uid: String,
        isGuest: Boolean,
        currentDisplayName: String,
        currentLanguage: AppLanguage,
        currentTheme: ThemeMode,
        currentUnits: UnitSystem
    ): Result<Unit> {
        userSettingsRepository.saveSettingsLocally(
            userId = if (isGuest) LOCAL_GUEST_UID else uid,
            displayName = currentDisplayName,
            preferredLanguage = currentLanguage,
            themeMode = currentTheme,
            unitSystem = currentUnits,
            enqueueSync = !isGuest
        )
        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(uid)
        }
        return Result.success(Unit)
    }

    /**
     * Offline-first health write: saves to Room + dedicated domain table (sleep / heart_rate) +
     * sync_queue FIRST, then schedules background WorkManager sync.
     */
    suspend fun addHealthMetric(
        uid: String,
        isGuest: Boolean,
        metricType: HealthMetricType,
        value: Double,
        secondaryValue: Double? = null,
        note: String? = null,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        val id = UUID.randomUUID().toString()
        val recordedAt = recordedAtMillis
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

        when (metricType) {
            HealthMetricType.HEART_RATE -> heartRateRepository.saveHeartRateLocally(
                id = id,
                userId = ownerUid,
                bpm = value,
                note = cleanNote,
                source = DataSource.PHONE_MANUAL.name,
                recordedAtMillis = recordedAt
            )
            HealthMetricType.SLEEP_HOURS -> sleepRepository.saveSleepLocally(
                id = id,
                userId = ownerUid,
                durationHours = value,
                note = cleanNote,
                source = DataSource.PHONE_MANUAL.name,
                recordedAtMillis = recordedAt
            )
            else -> {
                val payload = JSONObject().apply {
                    put("metricType", metricType.name)
                    put("value", value)
                    if (secondaryValue != null) put("secondaryValue", secondaryValue)
                    put("source", DataSource.PHONE_MANUAL.name)
                    if (cleanNote != null) put("note", cleanNote)
                    put("recordedAtMillis", recordedAt)
                }.toString()
                syncQueueRepository.enqueue(
                    entityType = SyncEntityType.HEALTH_METRIC,
                    entityId = id,
                    operation = SyncOperation.UPSERT,
                    userId = ownerUid,
                    payloadJson = payload,
                    originalTimestampMillis = recordedAt
                )
            }
        }

        localDb.healthMetricDao().upsert(
            HealthMetricEntity(
                id = id,
                userId = ownerUid,
                metricType = metricType.name,
                value = value,
                secondaryValue = secondaryValue,
                unit = metricType.unitLabel,
                note = cleanNote,
                source = DataSource.PHONE_MANUAL.name,
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = recordedAt
            )
        )

        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(ownerUid)
        }
        return Result.success(id)
    }

    suspend fun deleteHealthMetric(uid: String, isGuest: Boolean, metricId: String): Result<Unit> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        val existingList = localDb.healthMetricDao().getAllForUser(ownerUid)
        val existing = existingList.firstOrNull { it.id == metricId }
        val metricType = existing?.let { HealthMetricType.fromRaw(it.metricType) }

        when (metricType) {
            HealthMetricType.HEART_RATE -> heartRateRepository.markDeletedLocally(ownerUid, metricId)
            HealthMetricType.SLEEP_HOURS -> sleepRepository.markDeletedLocally(ownerUid, metricId)
            else -> syncQueueRepository.enqueue(
                entityType = SyncEntityType.HEALTH_METRIC,
                entityId = metricId,
                operation = SyncOperation.DELETE,
                userId = ownerUid,
                payloadJson = "{}",
                originalTimestampMillis = existing?.recordedAtMillis ?: System.currentTimeMillis()
            )
        }

        // Never delete unsynced local rows physically; mark pending deletion via sync_queue tombstone
        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(ownerUid)
        }
        return Result.success(Unit)
    }

    /**
     * Offline-first nutrition & water write: saves locally to Room (`food_entries` or `water_entries`
     * + `nutrition_logs` + `sync_queue`) FIRST, then schedules WorkManager sync.
     */
    suspend fun addNutritionLog(
        uid: String,
        isGuest: Boolean,
        title: String,
        mealType: MealType,
        calories: Double,
        proteinGrams: Double? = null,
        carbsGrams: Double? = null,
        fatGrams: Double? = null,
        fiberGrams: Double? = null,
        servingSize: String? = null,
        waterMl: Double? = null,
        note: String? = null
    ): Result<String> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        val id = UUID.randomUUID().toString()
        val recordedAt = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanServing = servingSize?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

        if (mealType == MealType.WATER) {
            waterRepository.saveWaterLocally(
                id = id,
                userId = ownerUid,
                title = cleanTitle,
                amountMl = waterMl ?: 0.0,
                note = cleanNote,
                recordedAtMillis = recordedAt
            )
        } else {
            foodRepository.saveFoodLocally(
                id = id,
                userId = ownerUid,
                title = cleanTitle,
                mealType = mealType.name,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                fiberGrams = fiberGrams,
                servingSize = cleanServing,
                note = cleanNote,
                recordedAtMillis = recordedAt
            )
        }

        localDb.nutritionLogDao().upsert(
            NutritionLogEntity(
                id = id,
                userId = ownerUid,
                title = cleanTitle,
                mealType = mealType.name,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                fiberGrams = fiberGrams,
                servingSize = cleanServing,
                waterMl = waterMl,
                note = cleanNote,
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = recordedAt
            )
        )

        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(ownerUid)
        }
        return Result.success(id)
    }

    suspend fun deleteNutritionLog(uid: String, isGuest: Boolean, logId: String): Result<Unit> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        val existing = localDb.nutritionLogDao().getAllForUser(ownerUid).firstOrNull { it.id == logId }
        val isWater = existing?.mealType == MealType.WATER.name
        if (isWater) {
            waterRepository.markDeletedLocally(ownerUid, logId)
        } else {
            foodRepository.markDeletedLocally(ownerUid, logId)
        }
        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(ownerUid)
        }
        return Result.success(Unit)
    }

    /**
     * Offline-first activity write: saves locally to Room (`activity_sessions` + `activity_logs`
     * + `sync_queue`) FIRST, then schedules WorkManager sync.
     */
    suspend fun addActivityLog(
        uid: String,
        isGuest: Boolean,
        title: String,
        activityType: ActivityType,
        durationMinutes: Int,
        steps: Int? = null,
        distanceKm: Double? = null,
        caloriesBurned: Double? = null,
        note: String? = null
    ): Result<String> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        val id = UUID.randomUUID().toString()
        val recordedAt = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

        activityRepository.saveActivityLocally(
            id = id,
            userId = ownerUid,
            title = cleanTitle,
            activityType = activityType.name,
            durationMinutes = durationMinutes,
            steps = steps,
            distanceKm = distanceKm,
            caloriesBurned = caloriesBurned,
            source = DataSource.PHONE_MANUAL.name,
            note = cleanNote,
            recordedAtMillis = recordedAt
        )

        localDb.activityLogDao().upsert(
            ActivityLogEntity(
                id = id,
                userId = ownerUid,
                title = cleanTitle,
                activityType = activityType.name,
                durationMinutes = durationMinutes,
                steps = steps,
                distanceKm = distanceKm,
                caloriesBurned = caloriesBurned,
                source = DataSource.PHONE_MANUAL.name,
                note = cleanNote,
                syncStatus = SyncStatus.PENDING,
                recordedAtMillis = recordedAt
            )
        )

        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(ownerUid)
        }
        return Result.success(id)
    }

    suspend fun deleteActivityLog(uid: String, isGuest: Boolean, logId: String): Result<Unit> {
        val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
        activityRepository.markDeletedLocally(ownerUid, logId)
        if (!isGuest) {
            syncScheduler?.enqueueImmediateSync(ownerUid)
        }
        return Result.success(Unit)
    }

    suspend fun triggerManualSync(uid: String, retryFailed: Boolean = true) {
        if (retryFailed) {
            syncScheduler?.retryFailedJobs(uid)
        } else {
            syncScheduler?.enqueueImmediateSync(uid)
        }
    }

    fun scheduleBackgroundSync(uid: String) {
        syncScheduler?.schedulePeriodicSync(uid)
        syncScheduler?.enqueueImmediateSync(uid)
    }

    fun observeIsBackgroundSyncRunning(uid: String): Flow<Boolean> =
        syncScheduler?.observeIsSyncRunning(uid) ?: flowOf(false)

    /**
     * Reassigns all locally recorded guest entries & queued sync jobs to the newly signed-in
     * Firebase UID (preserving UUIDs and original timestamps!) and enqueues WorkManager upload.
     * Never deletes unsynchronized local records.
     */
    suspend fun migrateLocalGuestDataToCloud(
        cloudUid: String,
        fallbackDisplayName: String,
        preferences: AppPreferences
    ): Result<Int> {
        val currentPrefs = preferences.preferences.value
        val preferredName = fallbackDisplayName.trim()
            .ifBlank { currentPrefs.guestDisplayName }
            .ifBlank { "LifeSync User" }

        // Ensure cloud profile exists; sync remote prefs down if profile already existed
        val profileResult = remote.ensureUserProfile(
            displayNameFallback = preferredName,
            preferredLanguage = currentPrefs.language,
            themeMode = currentPrefs.themeMode,
            unitSystem = currentPrefs.unitSystem
        )
        profileResult.onSuccess { profile ->
            preferences.syncFromRemote(
                themeMode = ThemeMode.fromRaw(profile.themeMode),
                language = AppLanguage.fromTag(profile.preferredLanguage),
                unitSystem = UnitSystem.fromRaw(profile.unitSystem)
            )
            userSettingsRepository.saveSettingsLocally(
                userId = cloudUid,
                displayName = profile.displayName,
                preferredLanguage = AppLanguage.fromTag(profile.preferredLanguage),
                themeMode = ThemeMode.fromRaw(profile.themeMode),
                unitSystem = UnitSystem.fromRaw(profile.unitSystem),
                enqueueSync = false
            )
        }

        val guestHealth = localDb.healthMetricDao().getAllForUser(LOCAL_GUEST_UID)
        val guestNutrition = localDb.nutritionLogDao().getAllForUser(LOCAL_GUEST_UID)
        val guestActivity = localDb.activityLogDao().getAllForUser(LOCAL_GUEST_UID)
        val totalGuestRecords = guestHealth.size + guestNutrition.size + guestActivity.size

        // Ensure legacy guest rows (created prior to v2 sync_queue) are queued with their original IDs & timestamps
        for (entity in guestHealth) {
            val type = when (HealthMetricType.fromRaw(entity.metricType)) {
                HealthMetricType.HEART_RATE -> SyncEntityType.HEART_RATE
                HealthMetricType.SLEEP_HOURS -> SyncEntityType.SLEEP
                else -> SyncEntityType.HEALTH_METRIC
            }
            if (localDb.syncQueueDao().getByEntity(type, entity.id) == null) {
                val payload = JSONObject().apply {
                    put("metricType", entity.metricType)
                    put("value", entity.value)
                    if (entity.secondaryValue != null) put("secondaryValue", entity.secondaryValue)
                    put("source", entity.source)
                    if (entity.note != null) put("note", entity.note)
                    put("recordedAtMillis", entity.recordedAtMillis)
                }.toString()
                syncQueueRepository.enqueue(type, entity.id, SyncOperation.UPSERT, cloudUid, payload, entity.recordedAtMillis)
            }
        }
        for (entity in guestNutrition) {
            val isWater = entity.mealType == MealType.WATER.name
            val type = if (isWater) SyncEntityType.WATER else SyncEntityType.FOOD
            if (localDb.syncQueueDao().getByEntity(type, entity.id) == null) {
                val payload = JSONObject().apply {
                    put("title", entity.title)
                    if (isWater) {
                        put("amountMl", entity.waterMl ?: 0.0)
                    } else {
                        put("mealType", entity.mealType)
                        put("calories", entity.calories)
                        if (entity.proteinGrams != null) put("proteinGrams", entity.proteinGrams)
                        if (entity.carbsGrams != null) put("carbsGrams", entity.carbsGrams)
                        if (entity.fatGrams != null) put("fatGrams", entity.fatGrams)
                        if (entity.fiberGrams != null) put("fiberGrams", entity.fiberGrams)
                        if (entity.servingSize != null) put("servingSize", entity.servingSize)
                    }
                    if (entity.note != null) put("note", entity.note)
                    put("recordedAtMillis", entity.recordedAtMillis)
                }.toString()
                syncQueueRepository.enqueue(type, entity.id, SyncOperation.UPSERT, cloudUid, payload, entity.recordedAtMillis)
            }
        }
        for (entity in guestActivity) {
            if (localDb.syncQueueDao().getByEntity(SyncEntityType.ACTIVITY, entity.id) == null) {
                val payload = JSONObject().apply {
                    put("title", entity.title)
                    put("activityType", entity.activityType)
                    put("durationMinutes", entity.durationMinutes)
                    if (entity.steps != null) put("steps", entity.steps)
                    if (entity.distanceKm != null) put("distanceKm", entity.distanceKm)
                    if (entity.caloriesBurned != null) put("caloriesBurned", entity.caloriesBurned)
                    put("source", entity.source)
                    if (entity.note != null) put("note", entity.note)
                    put("recordedAtMillis", entity.recordedAtMillis)
                }.toString()
                syncQueueRepository.enqueue(SyncEntityType.ACTIVITY, entity.id, SyncOperation.UPSERT, cloudUid, payload, entity.recordedAtMillis)
            }
        }

        // Reassign all local guest rows & queued jobs to cloudUid without dropping any data
        foodRepository.reassignUser(LOCAL_GUEST_UID, cloudUid)
        waterRepository.reassignUser(LOCAL_GUEST_UID, cloudUid)
        sleepRepository.reassignUser(LOCAL_GUEST_UID, cloudUid)
        heartRateRepository.reassignUser(LOCAL_GUEST_UID, cloudUid)
        activityRepository.reassignUser(LOCAL_GUEST_UID, cloudUid)
        localDb.healthMetricDao().reassignUser(LOCAL_GUEST_UID, cloudUid)
        localDb.nutritionLogDao().reassignUser(LOCAL_GUEST_UID, cloudUid)
        localDb.activityLogDao().reassignUser(LOCAL_GUEST_UID, cloudUid)
        syncQueueRepository.reassignUser(LOCAL_GUEST_UID, cloudUid)

        // Migrate AI Coach chat continuity
        val localMessages = localDb.aiMessageDao().getAllForUser(LOCAL_GUEST_UID)
        if (localMessages.isNotEmpty()) {
            localDb.aiMessageDao().upsertAll(localMessages.map { it.copy(userId = cloudUid) })
            localDb.aiMessageDao().clearForUser(LOCAL_GUEST_UID)
        }

        if (totalGuestRecords > 0) {
            preferences.resetGuestLogsSaved()
        }

        // Enqueue real background sync to upload all queued guest records with original UUIDs & timestamps
        syncScheduler?.schedulePeriodicSync(cloudUid)
        syncScheduler?.enqueueImmediateSync(cloudUid)

        return Result.success(totalGuestRecords)
    }

    fun observeAiMessages(uid: String): Flow<List<AiMessageEntity>> =
        localDb.aiMessageDao().observeByUser(uid)

    suspend fun saveAiMessage(message: AiMessageEntity) {
        localDb.aiMessageDao().upsert(message)
    }

    suspend fun clearAiMessages(uid: String) {
        localDb.aiMessageDao().clearForUser(uid)
    }
}

private fun HealthMetricEntity.toDto(): HealthMetricDto = HealthMetricDto(
    id = id,
    userId = userId,
    metricType = metricType,
    value = value,
    secondaryValue = secondaryValue,
    unit = unit,
    note = note,
    source = source,
    createdAt = Timestamp(Date(recordedAtMillis)),
    updatedAt = Timestamp(Date(recordedAtMillis))
)

private fun NutritionLogEntity.toDto(): NutritionLogDto = NutritionLogDto(
    id = id,
    userId = userId,
    title = title,
    mealType = mealType,
    calories = calories,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    fiberGrams = fiberGrams,
    servingSize = servingSize,
    waterMl = waterMl,
    note = note,
    createdAt = Timestamp(Date(recordedAtMillis)),
    updatedAt = Timestamp(Date(recordedAtMillis))
)

private fun ActivityLogEntity.toDto(): ActivityLogDto = ActivityLogDto(
    id = id,
    userId = userId,
    title = title,
    activityType = activityType,
    durationMinutes = durationMinutes,
    steps = steps,
    distanceKm = distanceKm,
    caloriesBurned = caloriesBurned,
    source = source,
    note = note,
    createdAt = Timestamp(Date(recordedAtMillis)),
    updatedAt = Timestamp(Date(recordedAtMillis))
)
