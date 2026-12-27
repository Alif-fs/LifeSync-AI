package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.ActivitySessionEntity
import com.example.data.local.entity.FoodEntryEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.HeartRateRecordEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SleepSessionEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncOperation
import com.example.data.local.entity.SyncStatus
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.local.entity.WaterEntryEntity
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.repository.LOCAL_GUEST_UID
import com.example.data.repository.SyncQueueRepository
import com.example.data.sync.SyncScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Production Android implementation of [BackupCloudGateway] delegating exclusively to the
 * custom-DB [FirestoreRepository] scoped to the authenticated user.
 */
class FirestoreBackupCloudGateway(
    private val firestoreRepository: FirestoreRepository
) : BackupCloudGateway {

    override suspend fun fetchProfile() = firestoreRepository.fetchUserProfile()

    override suspend fun fetchHealthMetrics() = firestoreRepository.fetchAllUserHealthMetrics()

    override suspend fun fetchNutritionLogs() = firestoreRepository.fetchAllUserNutritionLogs()

    override suspend fun fetchActivityLogs() = firestoreRepository.fetchAllUserActivityLogs()

    override suspend fun upsertHealthMetric(entity: HealthMetricEntity): Result<Unit> {
        return firestoreRepository.upsertHealthMetricWithId(
            docId = entity.id,
            metricType = HealthMetricType.fromRaw(entity.metricType),
            value = entity.value,
            secondaryValue = entity.secondaryValue,
            note = entity.note,
            source = DataSource.fromRaw(entity.source),
            recordedAtMillis = entity.recordedAtMillis
        ).map { }
    }

    override suspend fun upsertNutritionLog(entity: NutritionLogEntity): Result<Unit> {
        return firestoreRepository.upsertNutritionLogWithId(
            docId = entity.id,
            title = entity.title,
            mealType = MealType.fromRaw(entity.mealType),
            calories = entity.calories,
            proteinGrams = entity.proteinGrams,
            carbsGrams = entity.carbsGrams,
            fatGrams = entity.fatGrams,
            fiberGrams = entity.fiberGrams,
            servingSize = entity.servingSize,
            waterMl = entity.waterMl,
            note = entity.note,
            recordedAtMillis = entity.recordedAtMillis
        ).map { }
    }

    override suspend fun upsertActivityLog(entity: ActivityLogEntity): Result<Unit> {
        return firestoreRepository.upsertActivityLogWithId(
            docId = entity.id,
            title = entity.title,
            activityType = ActivityType.fromRaw(entity.activityType),
            durationMinutes = entity.durationMinutes,
            steps = entity.steps,
            distanceKm = entity.distanceKm,
            caloriesBurned = entity.caloriesBurned,
            source = DataSource.fromRaw(entity.source),
            note = entity.note,
            recordedAtMillis = entity.recordedAtMillis
        ).map { }
    }

    override suspend fun deleteHealthMetric(docId: String) =
        firestoreRepository.deleteHealthMetric(docId)

    override suspend fun deleteNutritionLog(docId: String) =
        firestoreRepository.deleteNutritionLog(docId)

    override suspend fun deleteActivityLog(docId: String) =
        firestoreRepository.deleteActivityLog(docId)

    override suspend fun upsertSettings(settings: UserSettingsEntity): Result<Unit> {
        val ensured = firestoreRepository.ensureUserProfile(
            displayNameFallback = settings.displayName,
            preferredLanguage = AppLanguage.fromTag(settings.preferredLanguage),
            themeMode = ThemeMode.fromRaw(settings.themeMode),
            unitSystem = UnitSystem.fromRaw(settings.unitSystem)
        )
        if (ensured.isFailure) return ensured.map { }
        return firestoreRepository.updateUserProfilePreferences(
            displayName = settings.displayName,
            preferredLanguage = AppLanguage.fromTag(settings.preferredLanguage),
            themeMode = ThemeMode.fromRaw(settings.themeMode),
            unitSystem = UnitSystem.fromRaw(settings.unitSystem)
        )
    }

    override suspend fun deleteAllUserCloudData(): Result<Int> =
        firestoreRepository.deleteAllUserCloudData()
}

/**
 * Coordinates manual/automatic Firebase backups, safe cloud-to-local restore & device migration,
 * failed upload recovery, private photo consent enforcement, personal data export/import, and
 * permanent account deletion.
 *
 * Guarantees:
 * 1. Only records belonging to the authenticated UID are backed up or restored.
 * 2. Private local food photographs are NEVER uploaded without explicit user consent
 *    (and cloud photo storage is disabled in this project configuration).
 * 3. Local records are NEVER deleted prior to confirmed successful backup.
 */
class BackupRecoveryManager(
    private val localDb: LifeSyncDatabase,
    private val cloudGateway: BackupCloudGateway,
    private val preferences: AppPreferences,
    private val syncScheduler: SyncScheduler? = null,
    private val authUidProvider: () -> String? = { Firebase.auth.currentUser?.uid },
    private val deleteAuthAccount: suspend () -> Result<Unit> = {
        val user = Firebase.auth.currentUser
        if (user == null) {
            Result.failure(IllegalStateException("Not signed in."))
        } else {
            try {
                val task = user.delete()
                var err: Exception? = null
                var done = false
                kotlinx.coroutines.suspendCancellableCoroutine<Unit> { cont ->
                    task.addOnCompleteListener { result ->
                        if (result.isSuccessful) {
                            done = true
                        } else {
                            err = result.exception
                        }
                        if (cont.isActive) cont.resumeWith(kotlin.Result.success(Unit))
                    }
                }
                if (done) Result.success(Unit) else Result.failure(err ?: IllegalStateException("Account deletion failed."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    },
    private val privatePhotosDirProvider: (() -> File?)? = null,
    private val currentDeviceLabelProvider: () -> String = {
        val m = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
        val model = Build.MODEL.orEmpty().ifBlank { "Device" }
        "$m $model"
    }
) {
    private val queueRepo = SyncQueueRepository(localDb)

    constructor(
        context: Context,
        localDb: LifeSyncDatabase,
        firestoreRepository: FirestoreRepository,
        preferences: AppPreferences,
        syncScheduler: SyncScheduler
    ) : this(
        localDb = localDb,
        cloudGateway = FirestoreBackupCloudGateway(firestoreRepository),
        preferences = preferences,
        syncScheduler = syncScheduler,
        privatePhotosDirProvider = { File(context.applicationContext.cacheDir, FOOD_SCANS_DIR_NAME) }
    )

    fun countLocalPrivatePhotos(): Int {
        val dir = privatePhotosDirProvider?.invoke() ?: return 0
        if (!dir.exists() || !dir.isDirectory) return 0
        return dir.listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
    }

    suspend fun loadSnapshot(uid: String, isGuest: Boolean, isOnline: Boolean): BackupDashboardSnapshot =
        withContext(Dispatchers.IO) {
            val ownerUid = if (isGuest) LOCAL_GUEST_UID else uid
            val health = localDb.healthMetricDao().getAllForUser(ownerUid)
            val nutrition = localDb.nutritionLogDao().getAllForUser(ownerUid)
            val activity = localDb.activityLogDao().getAllForUser(ownerUid)
            val aiMessages = localDb.aiMessageDao().getAllForUser(ownerUid)
            val queue = queueRepo.getAllForUser(ownerUid)
            val deleteIds = queue.filter { it.operation == SyncOperation.DELETE }.mapTo(hashSetOf()) { it.entityId }

            val activeHealth = health.filterNot { it.id in deleteIds }
            val activeNutrition = nutrition.filterNot { it.id in deleteIds }
            val activeActivity = activity.filterNot { it.id in deleteIds }
            val total = activeHealth.size + activeNutrition.size + activeActivity.size
            val synced = activeHealth.count { it.syncStatus == SyncStatus.SYNCED } +
                activeNutrition.count { it.syncStatus == SyncStatus.SYNCED } +
                activeActivity.count { it.syncStatus == SyncStatus.SYNCED }
            val failed = queue.count { it.status == SyncStatus.FAILED }
            val pending = queue.size
            val lastError = queue.firstOrNull { !it.lastError.isNullOrBlank() }?.lastError
            val prefs = preferences.preferences.value

            val status = when {
                isGuest -> BackupStatusLevel.LOCAL_ONLY
                !isOnline -> BackupStatusLevel.OFFLINE
                failed > 0 -> BackupStatusLevel.ATTENTION_NEEDED
                pending > 0 -> BackupStatusLevel.PENDING
                else -> BackupStatusLevel.PROTECTED
            }

            BackupDashboardSnapshot(
                statusLevel = status,
                isGuest = isGuest,
                isOnline = isOnline,
                localTotalRecords = total,
                syncedRecords = synced,
                pendingCount = pending,
                failedCount = failed,
                aiMessageCount = aiMessages.size,
                localPrivatePhotosCount = countLocalPrivatePhotos(),
                lastBackupSuccessMillis = if (isGuest) 0L else preferences.getLastBackupTimestamp(ownerUid),
                lastBackupRecordCount = if (isGuest) 0 else preferences.getLastBackupCount(ownerUid),
                lastBackupDeviceLabel = if (isGuest) "" else preferences.getLastBackupDeviceLabel(ownerUid),
                lastRestoreSuccessMillis = if (isGuest) 0L else preferences.getLastRestoreTimestamp(ownerUid),
                autoBackupEnabled = prefs.autoBackupEnabled,
                autoBackupWifiOnly = prefs.autoBackupWifiOnly,
                uploadPrivatePhotosConsent = prefs.uploadPrivatePhotosConsent,
                cloudPhotoStorageAvailable = false,
                currentDeviceLabel = currentDeviceLabelProvider(),
                lastErrorMessage = lastError
            )
        }

    /**
     * Runs a full, verified manual cloud backup for the authenticated user.
     * - Strictly refuses cross-user records.
     * - Deduplicates by record UUID.
     * - Never uploads private local food photographs without explicit consent & storage support.
     * - Never deletes local records unless cloud confirms upload/deletion.
     * - Only updates `lastBackupSuccessMillis` when every record succeeds with zero failures.
     */
    suspend fun runManualBackup(
        expectedUid: String,
        retryFailedFirst: Boolean = true
    ): Result<BackupExecutionResult> = withContext(Dispatchers.IO) {
        val authUid = authUidProvider()
        if (authUid.isNullOrBlank() || authUid != expectedUid) {
            return@withContext Result.failure(
                IllegalStateException("Please sign in with Google to back up your data.")
            )
        }

        if (retryFailedFirst) {
            queueRepo.resetFailedForUser(authUid)
        }

        val prefs = preferences.preferences.value
        val photosCount = countLocalPrivatePhotos()
        val allowPhotos = BackupEngine.shouldUploadPrivatePhotos(
            userConsented = prefs.uploadPrivatePhotosConsent,
            cloudPhotoStorageAvailable = false
        )
        val skippedPhotos = if (!allowPhotos) photosCount else 0

        val allQueueJobs = queueRepo.getAllForUser(authUid)
        val pendingDeleteIds = allQueueJobs
            .filter { it.operation == SyncOperation.DELETE }
            .mapTo(hashSetOf()) { it.entityId }

        var uploadedCount = 0
        var deletedRemoteCount = 0
        var failedCount = 0
        var skippedDuplicates = 0
        var skippedUnauthorized = 0
        var lastError: String? = null

        // 1. Process pending remote DELETE tombstones first (never remove local row until remote succeeds)
        for (job in allQueueJobs.filter { it.operation == SyncOperation.DELETE }) {
            if (!BackupEngine.isRecordOwnedByUser(job.userId, authUid)) {
                skippedUnauthorized += 1
                continue
            }
            val delRes = when (job.entityType) {
                SyncEntityType.FOOD, SyncEntityType.WATER -> cloudGateway.deleteNutritionLog(job.entityId)
                SyncEntityType.SLEEP, SyncEntityType.HEART_RATE, SyncEntityType.HEALTH_METRIC ->
                    cloudGateway.deleteHealthMetric(job.entityId)
                SyncEntityType.ACTIVITY -> cloudGateway.deleteActivityLog(job.entityId)
                else -> Result.success(Unit)
            }
            if (delRes.isSuccess) {
                purgeConfirmedDelete(job, authUid)
                queueRepo.markCompleted(job.queueId)
                deletedRemoteCount += 1
            } else {
                val msg = delRes.exceptionOrNull()?.localizedMessage ?: "Delete sync failed"
                queueRepo.markFailed(job, msg, System.currentTimeMillis())
                failedCount += 1
                lastError = msg
            }
        }

        // 2. Plan deduplicated, owner-verified UPSERTs (active local records only)
        val healthPlan = BackupEngine.planBackupRecords(
            localRecords = localDb.healthMetricDao().getAllForUser(authUid).filterNot { it.id in pendingDeleteIds },
            authenticatedUid = authUid,
            idOf = { it.id },
            ownerOf = { it.userId },
            syncStatusOf = { it.syncStatus },
            forceIncludeSynced = false
        )
        val nutritionPlan = BackupEngine.planBackupRecords(
            localRecords = localDb.nutritionLogDao().getAllForUser(authUid).filterNot { it.id in pendingDeleteIds },
            authenticatedUid = authUid,
            idOf = { it.id },
            ownerOf = { it.userId },
            syncStatusOf = { it.syncStatus },
            forceIncludeSynced = false
        )
        val activityPlan = BackupEngine.planBackupRecords(
            localRecords = localDb.activityLogDao().getAllForUser(authUid).filterNot { it.id in pendingDeleteIds },
            authenticatedUid = authUid,
            idOf = { it.id },
            ownerOf = { it.userId },
            syncStatusOf = { it.syncStatus },
            forceIncludeSynced = false
        )

        skippedDuplicates += healthPlan.skippedDuplicateIds + nutritionPlan.skippedDuplicateIds + activityPlan.skippedDuplicateIds
        skippedUnauthorized += healthPlan.skippedUnauthorized + nutritionPlan.skippedUnauthorized + activityPlan.skippedUnauthorized

        // 3. Upload Health Metrics
        for (entity in healthPlan.toUpload) {
            val res = cloudGateway.upsertHealthMetric(entity)
            if (res.isSuccess) {
                localDb.healthMetricDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.sleepSessionDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.heartRateRecordDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.syncQueueDao().deleteByEntity(healthEntityType(entity.metricType), entity.id)
                localDb.syncQueueDao().deleteByEntity(SyncEntityType.HEALTH_METRIC, entity.id)
                uploadedCount += 1
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Health backup failed"
                localDb.healthMetricDao().updateSyncStatus(entity.id, SyncStatus.FAILED)
                val existingJob = queueRepo.enqueue(
                    entityType = healthEntityType(entity.metricType),
                    entityId = entity.id,
                    operation = SyncOperation.UPSERT,
                    userId = authUid,
                    payloadJson = JSONObject().apply {
                        put("metricType", entity.metricType)
                        put("value", entity.value)
                        if (entity.secondaryValue != null) put("secondaryValue", entity.secondaryValue)
                        put("source", entity.source)
                        if (entity.note != null) put("note", entity.note)
                        put("recordedAtMillis", entity.recordedAtMillis)
                    }.toString(),
                    originalTimestampMillis = entity.recordedAtMillis
                )
                queueRepo.markFailed(existingJob, msg, System.currentTimeMillis())
                failedCount += 1
                lastError = msg
            }
        }

        // 4. Upload Nutrition & Hydration Logs
        for (entity in nutritionPlan.toUpload) {
            val res = cloudGateway.upsertNutritionLog(entity)
            if (res.isSuccess) {
                localDb.nutritionLogDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.foodEntryDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.waterEntryDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.syncQueueDao().deleteByEntity(nutritionEntityType(entity.mealType), entity.id)
                uploadedCount += 1
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Nutrition backup failed"
                localDb.nutritionLogDao().updateSyncStatus(entity.id, SyncStatus.FAILED)
                val isWater = entity.mealType == MealType.WATER.name
                val existingJob = queueRepo.enqueue(
                    entityType = nutritionEntityType(entity.mealType),
                    entityId = entity.id,
                    operation = SyncOperation.UPSERT,
                    userId = authUid,
                    payloadJson = JSONObject().apply {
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
                    }.toString(),
                    originalTimestampMillis = entity.recordedAtMillis
                )
                queueRepo.markFailed(existingJob, msg, System.currentTimeMillis())
                failedCount += 1
                lastError = msg
            }
        }

        // 5. Upload Activity Logs
        for (entity in activityPlan.toUpload) {
            val res = cloudGateway.upsertActivityLog(entity)
            if (res.isSuccess) {
                localDb.activityLogDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.activitySessionDao().updateSyncStatus(entity.id, SyncStatus.SYNCED)
                localDb.syncQueueDao().deleteByEntity(SyncEntityType.ACTIVITY, entity.id)
                uploadedCount += 1
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Activity backup failed"
                localDb.activityLogDao().updateSyncStatus(entity.id, SyncStatus.FAILED)
                val existingJob = queueRepo.enqueue(
                    entityType = SyncEntityType.ACTIVITY,
                    entityId = entity.id,
                    operation = SyncOperation.UPSERT,
                    userId = authUid,
                    payloadJson = JSONObject().apply {
                        put("title", entity.title)
                        put("activityType", entity.activityType)
                        put("durationMinutes", entity.durationMinutes)
                        if (entity.steps != null) put("steps", entity.steps)
                        if (entity.distanceKm != null) put("distanceKm", entity.distanceKm)
                        if (entity.caloriesBurned != null) put("caloriesBurned", entity.caloriesBurned)
                        put("source", entity.source)
                        if (entity.note != null) put("note", entity.note)
                        put("recordedAtMillis", entity.recordedAtMillis)
                    }.toString(),
                    originalTimestampMillis = entity.recordedAtMillis
                )
                queueRepo.markFailed(existingJob, msg, System.currentTimeMillis())
                failedCount += 1
                lastError = msg
            }
        }

        // 6. Backup user settings when present & pending
        val localSettings = localDb.userSettingsDao().getByUser(authUid)
        if (localSettings != null && localSettings.syncStatus != SyncStatus.SYNCED) {
            val res = cloudGateway.upsertSettings(localSettings)
            if (res.isSuccess) {
                localDb.userSettingsDao().updateSyncStatus(authUid, SyncStatus.SYNCED)
                localDb.syncQueueDao().deleteByEntity(SyncEntityType.USER_SETTINGS, authUid)
                uploadedCount += 1
            } else {
                failedCount += 1
                lastError = res.exceptionOrNull()?.localizedMessage ?: "Settings backup failed"
            }
        }

        val now = System.currentTimeMillis()
        if (failedCount == 0) {
            val totalBackedUp = localDb.healthMetricDao().getAllForUser(authUid).size +
                localDb.nutritionLogDao().getAllForUser(authUid).size +
                localDb.activityLogDao().getAllForUser(authUid).size
            preferences.recordSuccessfulBackup(
                userId = authUid,
                timestampMillis = now,
                recordCount = totalBackedUp,
                deviceLabel = currentDeviceLabelProvider()
            )
        }

        Result.success(
            BackupExecutionResult(
                uploadedCount = uploadedCount,
                deletedRemoteCount = deletedRemoteCount,
                skippedDuplicates = skippedDuplicates,
                skippedUnauthorizedOwner = skippedUnauthorized,
                failedCount = failedCount,
                privatePhotosSkipped = skippedPhotos,
                timestampMillis = if (failedCount == 0) now else preferences.getLastBackupTimestamp(authUid),
                lastError = lastError
            )
        )
    }

    /**
     * Restores the authenticated user's cloud records into local Room storage (for recovery or
     * migrating to a new device). Skips duplicates and NEVER overwrites unsynced local edits.
     */
    suspend fun restoreFromCloud(expectedUid: String): Result<RestoreExecutionResult> =
        withContext(Dispatchers.IO) {
            val authUid = authUidProvider()
            if (authUid.isNullOrBlank() || authUid != expectedUid) {
                return@withContext Result.failure(
                    IllegalStateException("Please sign in with Google to restore your records.")
                )
            }

            val profileRes = cloudGateway.fetchProfile()
            val healthRes = cloudGateway.fetchHealthMetrics()
            val nutritionRes = cloudGateway.fetchNutritionLogs()
            val activityRes = cloudGateway.fetchActivityLogs()

            val firstFailure = listOf(profileRes, healthRes, nutritionRes, activityRes)
                .firstOrNull { it.isFailure }
            if (firstFailure != null) {
                return@withContext Result.failure(
                    firstFailure.exceptionOrNull() ?: IllegalStateException("Failed to fetch cloud backup.")
                )
            }

            val pendingDeleteIds = queueRepo.getAllForUser(authUid)
                .filter { it.operation == SyncOperation.DELETE }
                .mapTo(hashSetOf()) { it.entityId }

            val remoteHealth = healthRes.getOrThrow()
            val remoteNutrition = nutritionRes.getOrThrow()
            val remoteActivity = activityRes.getOrThrow()

            val healthPlan = BackupEngine.planRestoreMerge(
                remoteRecords = remoteHealth,
                localRecords = localDb.healthMetricDao().getAllForUser(authUid),
                authenticatedUid = authUid,
                remoteIdOf = { it.id },
                remoteOwnerOf = { it.userId },
                localIdOf = { it.id },
                localSyncStatusOf = { it.syncStatus },
                pendingDeleteIds = pendingDeleteIds,
                isSameContent = BackupEngine::isSameHealth,
                toLocalEntity = { dto ->
                    HealthMetricEntity(
                        id = dto.id,
                        userId = authUid,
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
            )
            if (healthPlan.toInsertLocally.isNotEmpty()) {
                localDb.healthMetricDao().upsertAll(healthPlan.toInsertLocally)
                // Keep specialized domain tables synchronized for analytics/offline views
                healthPlan.toInsertLocally.forEach { entity ->
                    when (HealthMetricType.fromRaw(entity.metricType)) {
                        HealthMetricType.SLEEP_HOURS -> localDb.sleepSessionDao().upsert(
                            SleepSessionEntity(
                                id = entity.id,
                                userId = authUid,
                                durationHours = entity.value,
                                note = entity.note,
                                source = entity.source,
                                syncStatus = SyncStatus.SYNCED,
                                recordedAtMillis = entity.recordedAtMillis
                            )
                        )
                        HealthMetricType.HEART_RATE -> localDb.heartRateRecordDao().upsert(
                            HeartRateRecordEntity(
                                id = entity.id,
                                userId = authUid,
                                bpm = entity.value,
                                note = entity.note,
                                source = entity.source,
                                syncStatus = SyncStatus.SYNCED,
                                recordedAtMillis = entity.recordedAtMillis
                            )
                        )
                        else -> Unit
                    }
                }
            }

            val nutritionPlan = BackupEngine.planRestoreMerge(
                remoteRecords = remoteNutrition,
                localRecords = localDb.nutritionLogDao().getAllForUser(authUid),
                authenticatedUid = authUid,
                remoteIdOf = { it.id },
                remoteOwnerOf = { it.userId },
                localIdOf = { it.id },
                localSyncStatusOf = { it.syncStatus },
                pendingDeleteIds = pendingDeleteIds,
                isSameContent = BackupEngine::isSameNutrition,
                toLocalEntity = { dto ->
                    NutritionLogEntity(
                        id = dto.id,
                        userId = authUid,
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
            )
            if (nutritionPlan.toInsertLocally.isNotEmpty()) {
                localDb.nutritionLogDao().upsertAll(nutritionPlan.toInsertLocally)
                nutritionPlan.toInsertLocally.forEach { entity ->
                    if (entity.mealType == MealType.WATER.name) {
                        localDb.waterEntryDao().upsert(
                            WaterEntryEntity(
                                id = entity.id,
                                userId = authUid,
                                title = entity.title,
                                amountMl = entity.waterMl ?: 0.0,
                                note = entity.note,
                                syncStatus = SyncStatus.SYNCED,
                                recordedAtMillis = entity.recordedAtMillis
                            )
                        )
                    } else {
                        localDb.foodEntryDao().upsert(
                            FoodEntryEntity(
                                id = entity.id,
                                userId = authUid,
                                title = entity.title,
                                mealType = entity.mealType,
                                calories = entity.calories,
                                proteinGrams = entity.proteinGrams,
                                carbsGrams = entity.carbsGrams,
                                fatGrams = entity.fatGrams,
                                fiberGrams = entity.fiberGrams,
                                servingSize = entity.servingSize,
                                note = entity.note,
                                syncStatus = SyncStatus.SYNCED,
                                recordedAtMillis = entity.recordedAtMillis
                            )
                        )
                    }
                }
            }

            val activityPlan = BackupEngine.planRestoreMerge(
                remoteRecords = remoteActivity,
                localRecords = localDb.activityLogDao().getAllForUser(authUid),
                authenticatedUid = authUid,
                remoteIdOf = { it.id },
                remoteOwnerOf = { it.userId },
                localIdOf = { it.id },
                localSyncStatusOf = { it.syncStatus },
                pendingDeleteIds = pendingDeleteIds,
                isSameContent = BackupEngine::isSameActivity,
                toLocalEntity = { dto ->
                    ActivityLogEntity(
                        id = dto.id,
                        userId = authUid,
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
            )
            if (activityPlan.toInsertLocally.isNotEmpty()) {
                localDb.activityLogDao().upsertAll(activityPlan.toInsertLocally)
                activityPlan.toInsertLocally.forEach { entity ->
                    localDb.activitySessionDao().upsert(
                        ActivitySessionEntity(
                            id = entity.id,
                            userId = authUid,
                            title = entity.title,
                            activityType = entity.activityType,
                            durationMinutes = entity.durationMinutes,
                            steps = entity.steps,
                            distanceKm = entity.distanceKm,
                            caloriesBurned = entity.caloriesBurned,
                            source = entity.source,
                            note = entity.note,
                            syncStatus = SyncStatus.SYNCED,
                            recordedAtMillis = entity.recordedAtMillis
                        )
                    )
                }
            }

            var settingsRestored = false
            val remoteProfile = profileRes.getOrNull()
            if (remoteProfile != null && BackupEngine.isRecordOwnedByUser(remoteProfile.userId, authUid)) {
                val lang = AppLanguage.fromTag(remoteProfile.preferredLanguage)
                val theme = ThemeMode.fromRaw(remoteProfile.themeMode)
                val units = UnitSystem.fromRaw(remoteProfile.unitSystem)
                preferences.syncFromRemote(theme, lang, units)
                localDb.userSettingsDao().upsert(
                    UserSettingsEntity(
                        userId = authUid,
                        displayName = remoteProfile.displayName,
                        preferredLanguage = lang.tag,
                        themeMode = theme.name,
                        unitSystem = units.name,
                        syncStatus = SyncStatus.SYNCED,
                        updatedAtMillis = remoteProfile.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                )
                settingsRestored = true
            }

            val now = System.currentTimeMillis()
            preferences.recordSuccessfulRestore(authUid, now)

            Result.success(
                RestoreExecutionResult(
                    restoredHealthCount = healthPlan.toInsertLocally.size,
                    restoredNutritionCount = nutritionPlan.toInsertLocally.size,
                    restoredActivityCount = activityPlan.toInsertLocally.size,
                    duplicatesSkipped = healthPlan.duplicatesSkipped + nutritionPlan.duplicatesSkipped + activityPlan.duplicatesSkipped,
                    preservedLocalUnsynced = healthPlan.preservedUnsyncedLocal + nutritionPlan.preservedUnsyncedLocal + activityPlan.preservedUnsyncedLocal,
                    unauthorizedSkipped = healthPlan.unauthorizedSkipped + nutritionPlan.unauthorizedSkipped + activityPlan.unauthorizedSkipped,
                    settingsRestored = settingsRestored,
                    timestampMillis = now
                )
            )
        }

    /**
     * Collects all personal records strictly belonging to [ownerUid] for portable JSON/CSV export.
     */
    suspend fun buildPersonalDataBundle(ownerUid: String): PersonalDataBundle =
        withContext(Dispatchers.IO) {
            PersonalDataBundle(
                exportedAtMillis = System.currentTimeMillis(),
                appVersion = BuildConfig.VERSION_NAME,
                deviceLabel = currentDeviceLabelProvider(),
                privatePhotosIncluded = false,
                userSettings = localDb.userSettingsDao().getByUser(ownerUid),
                healthMetrics = localDb.healthMetricDao().getAllForUser(ownerUid),
                nutritionLogs = localDb.nutritionLogDao().getAllForUser(ownerUid),
                activityLogs = localDb.activityLogDao().getAllForUser(ownerUid),
                devices = localDb.deviceInfoDao().getAllForUser(ownerUid),
                aiMessages = localDb.aiMessageDao().getAllForUser(ownerUid)
            )
        }

    suspend fun exportPersonalDataToUri(
        context: Context,
        uri: Uri,
        ownerUid: String,
        asCsv: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val bundle = buildPersonalDataBundle(ownerUid)
            val content = if (asCsv) {
                BackupEngine.buildPersonalDataCsv(bundle)
            } else {
                BackupEngine.buildPersonalDataJson(bundle)
            }
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Could not open destination file."))
            outputStream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            Result.success(bundle.totalRecords)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Imports a portable LifeSync AI JSON backup into local Room storage (offline device migration).
     * Prevents duplicates by UUID and never overwrites unsynced local records.
     */
    suspend fun importPersonalDataFromUri(
        context: Context,
        uri: Uri,
        targetUid: String,
        isGuest: Boolean
    ): Result<RestoreExecutionResult> = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext Result.failure(IllegalStateException("Could not read selected backup file."))

            importPersonalDataJson(raw, targetUid, isGuest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importPersonalDataJson(
        rawJson: String,
        targetUid: String,
        isGuest: Boolean
    ): Result<RestoreExecutionResult> = withContext(Dispatchers.IO) {
        val parsed = BackupEngine.parsePersonalDataJson(rawJson, targetUid)
        if (parsed.isFailure) return@withContext Result.failure(parsed.exceptionOrNull()!!)
        val bundle = parsed.getOrThrow()

        val existingHealthIds = localDb.healthMetricDao().getAllForUser(targetUid).mapTo(hashSetOf()) { it.id }
        val existingNutritionIds = localDb.nutritionLogDao().getAllForUser(targetUid).mapTo(hashSetOf()) { it.id }
        val existingActivityIds = localDb.activityLogDao().getAllForUser(targetUid).mapTo(hashSetOf()) { it.id }

        var dupes = 0
        val newHealth = bundle.healthMetrics.filter {
            if (it.id in existingHealthIds) {
                dupes += 1
                false
            } else true
        }
        val newNutrition = bundle.nutritionLogs.filter {
            if (it.id in existingNutritionIds) {
                dupes += 1
                false
            } else true
        }
        val newActivity = bundle.activityLogs.filter {
            if (it.id in existingActivityIds) {
                dupes += 1
                false
            } else true
        }

        if (newHealth.isNotEmpty()) {
            localDb.healthMetricDao().upsertAll(newHealth)
            newHealth.forEach { entity ->
                if (!isGuest) {
                    queueRepo.enqueue(
                        entityType = healthEntityType(entity.metricType),
                        entityId = entity.id,
                        operation = SyncOperation.UPSERT,
                        userId = targetUid,
                        payloadJson = JSONObject().apply {
                            put("metricType", entity.metricType)
                            put("value", entity.value)
                            if (entity.secondaryValue != null) put("secondaryValue", entity.secondaryValue)
                            put("source", entity.source)
                            if (entity.note != null) put("note", entity.note)
                            put("recordedAtMillis", entity.recordedAtMillis)
                        }.toString(),
                        originalTimestampMillis = entity.recordedAtMillis
                    )
                }
            }
        }
        if (newNutrition.isNotEmpty()) {
            localDb.nutritionLogDao().upsertAll(newNutrition)
            newNutrition.forEach { entity ->
                if (!isGuest) {
                    val isWater = entity.mealType == MealType.WATER.name
                    queueRepo.enqueue(
                        entityType = nutritionEntityType(entity.mealType),
                        entityId = entity.id,
                        operation = SyncOperation.UPSERT,
                        userId = targetUid,
                        payloadJson = JSONObject().apply {
                            put("title", entity.title)
                            if (isWater) put("amountMl", entity.waterMl ?: 0.0)
                            else {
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
                        }.toString(),
                        originalTimestampMillis = entity.recordedAtMillis
                    )
                }
            }
        }
        if (newActivity.isNotEmpty()) {
            localDb.activityLogDao().upsertAll(newActivity)
            newActivity.forEach { entity ->
                if (!isGuest) {
                    queueRepo.enqueue(
                        entityType = SyncEntityType.ACTIVITY,
                        entityId = entity.id,
                        operation = SyncOperation.UPSERT,
                        userId = targetUid,
                        payloadJson = JSONObject().apply {
                            put("title", entity.title)
                            put("activityType", entity.activityType)
                            put("durationMinutes", entity.durationMinutes)
                            if (entity.steps != null) put("steps", entity.steps)
                            if (entity.distanceKm != null) put("distanceKm", entity.distanceKm)
                            if (entity.caloriesBurned != null) put("caloriesBurned", entity.caloriesBurned)
                            put("source", entity.source)
                            if (entity.note != null) put("note", entity.note)
                            put("recordedAtMillis", entity.recordedAtMillis)
                        }.toString(),
                        originalTimestampMillis = entity.recordedAtMillis
                    )
                }
            }
        }

        if (bundle.aiMessages.isNotEmpty()) {
            val existingAiIds = localDb.aiMessageDao().getAllForUser(targetUid).mapTo(hashSetOf()) { it.id }
            val newAi = bundle.aiMessages.filterNot { it.id in existingAiIds }
            if (newAi.isNotEmpty()) localDb.aiMessageDao().upsertAll(newAi)
        }

        var settingsRestored = false
        bundle.userSettings?.let { s ->
            preferences.syncFromRemote(
                themeMode = ThemeMode.fromRaw(s.themeMode),
                language = AppLanguage.fromTag(s.preferredLanguage),
                unitSystem = UnitSystem.fromRaw(s.unitSystem)
            )
            localDb.userSettingsDao().upsert(s)
            settingsRestored = true
        }

        if (!isGuest && (newHealth.isNotEmpty() || newNutrition.isNotEmpty() || newActivity.isNotEmpty())) {
            syncScheduler?.enqueueImmediateSync(targetUid)
        }

        val now = System.currentTimeMillis()
        preferences.recordSuccessfulRestore(targetUid, now)

        Result.success(
            RestoreExecutionResult(
                restoredHealthCount = newHealth.size,
                restoredNutritionCount = newNutrition.size,
                restoredActivityCount = newActivity.size,
                duplicatesSkipped = dupes,
                preservedLocalUnsynced = 0,
                unauthorizedSkipped = 0,
                settingsRestored = settingsRestored,
                timestampMillis = now
            )
        )
    }

    fun applyAutoBackupPreference(uid: String, isGuest: Boolean, enabled: Boolean, wifiOnly: Boolean) {
        preferences.setAutoBackupEnabled(enabled)
        preferences.setAutoBackupWifiOnly(wifiOnly)
        if (!isGuest && uid.isNotBlank()) {
            if (enabled) {
                syncScheduler?.schedulePeriodicSync(uid, wifiOnly = wifiOnly)
            } else {
                syncScheduler?.cancelPeriodicSync(uid)
            }
        }
    }

    /**
     * Permanently deletes ONLY the specified user's cloud data, local Room rows, queued jobs,
     * backup timestamps, temporary food scanner photos, and attempts Firebase Auth deletion.
     * Never touches any other user's local records.
     */
    suspend fun deleteAccountAndData(
        expectedUid: String,
        isGuest: Boolean
    ): AccountDeletionResult = withContext(NonCancellable + Dispatchers.IO) {
        if (isGuest) {
            clearLocalUserRecords(LOCAL_GUEST_UID)
            val photosDeleted = clearTempFoodPhotos()
            preferences.resetGuestLogsSaved()
            return@withContext AccountDeletionResult(
                cloudDeletedCount = 0,
                localRecordsCleared = true,
                privatePhotosCleared = photosDeleted,
                authAccountDeleted = false
            )
        }

        val authUid = authUidProvider()
        if (authUid.isNullOrBlank() || authUid != expectedUid) {
            return@withContext AccountDeletionResult(
                errorMessage = "Authentication mismatch. Please sign in again before deleting."
            )
        }

        syncScheduler?.cancelAllUserSyncWork(authUid)

        // 1. Delete cloud Firestore records first; if cloud deletion fails, keep local records safe.
        val cloudRes = cloudGateway.deleteAllUserCloudData()
        if (cloudRes.isFailure) {
            return@withContext AccountDeletionResult(
                cloudDeletedCount = 0,
                localRecordsCleared = false,
                errorMessage = cloudRes.exceptionOrNull()?.localizedMessage ?: "Failed to delete cloud records."
            )
        }
        val deletedCloudCount = cloudRes.getOrDefault(0)

        // 2. Delete ONLY this user's local Room rows & backup metadata
        clearLocalUserRecords(authUid)
        preferences.clearAccountBackupMetadata(authUid)
        val photosCleared = clearTempFoodPhotos()

        // 3. Delete Firebase Auth account (may require recent login)
        val authRes = deleteAuthAccount()
        val requiresReauth = authRes.exceptionOrNull() is FirebaseAuthRecentLoginRequiredException
        AccountDeletionResult(
            cloudDeletedCount = deletedCloudCount,
            localRecordsCleared = true,
            privatePhotosCleared = photosCleared,
            authAccountDeleted = authRes.isSuccess,
            requiresReauthentication = requiresReauth,
            errorMessage = if (authRes.isFailure && !requiresReauth) {
                authRes.exceptionOrNull()?.localizedMessage
            } else null
        )
    }

    private suspend fun clearLocalUserRecords(targetUid: String) {
        localDb.healthMetricDao().clearForUser(targetUid)
        localDb.nutritionLogDao().clearForUser(targetUid)
        localDb.activityLogDao().clearForUser(targetUid)
        localDb.aiMessageDao().clearForUser(targetUid)
        localDb.foodEntryDao().clearForUser(targetUid)
        localDb.waterEntryDao().clearForUser(targetUid)
        localDb.sleepSessionDao().clearForUser(targetUid)
        localDb.heartRateRecordDao().clearForUser(targetUid)
        localDb.activitySessionDao().clearForUser(targetUid)
        localDb.userSettingsDao().clearForUser(targetUid)
        localDb.deviceInfoDao().clearForUser(targetUid)
        localDb.syncQueueDao().clearForUser(targetUid)
    }

    private fun clearTempFoodPhotos(): Int {
        val dir = privatePhotosDirProvider?.invoke() ?: return 0
        if (!dir.exists() || !dir.isDirectory) return 0
        var count = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.delete()) count += 1
        }
        return count
    }

    private suspend fun purgeConfirmedDelete(job: com.example.data.local.entity.SyncQueueEntity, uid: String) {
        when (job.entityType) {
            SyncEntityType.FOOD -> {
                localDb.foodEntryDao().purgeConfirmedDelete(job.entityId)
                localDb.nutritionLogDao().deleteById(uid, job.entityId)
            }
            SyncEntityType.WATER -> {
                localDb.waterEntryDao().purgeConfirmedDelete(job.entityId)
                localDb.nutritionLogDao().deleteById(uid, job.entityId)
            }
            SyncEntityType.SLEEP -> {
                localDb.sleepSessionDao().purgeConfirmedDelete(job.entityId)
                localDb.healthMetricDao().deleteById(uid, job.entityId)
            }
            SyncEntityType.HEART_RATE -> {
                localDb.heartRateRecordDao().purgeConfirmedDelete(job.entityId)
                localDb.healthMetricDao().deleteById(uid, job.entityId)
            }
            SyncEntityType.HEALTH_METRIC -> localDb.healthMetricDao().deleteById(uid, job.entityId)
            SyncEntityType.ACTIVITY -> {
                localDb.activitySessionDao().purgeConfirmedDelete(job.entityId)
                localDb.activityLogDao().deleteById(uid, job.entityId)
            }
        }
    }

    private fun healthEntityType(metricType: String): String = when (HealthMetricType.fromRaw(metricType)) {
        HealthMetricType.SLEEP_HOURS -> SyncEntityType.SLEEP
        HealthMetricType.HEART_RATE -> SyncEntityType.HEART_RATE
        else -> SyncEntityType.HEALTH_METRIC
    }

    private fun nutritionEntityType(mealType: String): String =
        if (mealType == MealType.WATER.name) SyncEntityType.WATER else SyncEntityType.FOOD

    companion object {
        private const val FOOD_SCANS_DIR_NAME = "food_scans"
    }
}
