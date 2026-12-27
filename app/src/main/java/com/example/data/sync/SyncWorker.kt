package com.example.data.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncOperation
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.SyncStatus
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.repository.LOCAL_GUEST_UID
import com.example.data.repository.SyncQueueRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

/**
 * Executes real queued offline-first Firestore operations via WorkManager.
 * - Leaves all local rows & queue entries untouched when signed out or offline.
 * - Uses UUID document IDs so retries never create duplicate records.
 * - Preserves original offline recording timestamps.
 * - Applies exponential backoff on transient failures and never deletes unsynced records.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            // Signed out / guest mode: preserve every queued local record untouched
            return Result.success()
        }

        val requestedUserId = inputData.getString(KEY_USER_ID)
        val cloudUid = currentUser.uid
        if (!requestedUserId.isNullOrBlank() && requestedUserId != LOCAL_GUEST_UID && requestedUserId != cloudUid) {
            // Auth state changed before worker started; do not sync across accounts
            return Result.success()
        }

        val db = LifeSyncDatabase.getInstance(applicationContext)
        val queueRepo = SyncQueueRepository(db)
        val firestoreRepo = FirestoreRepository(applicationContext)
        val preferences = AppPreferences(applicationContext)

        val now = System.currentTimeMillis()
        val jobs = queueRepo.getEligibleJobs(cloudUid, now)
        if (jobs.isEmpty()) {
            return Result.success()
        }

        var hadFailure = false
        var syncedAny = false

        for (job in jobs) {
            queueRepo.markInProgress(job.queueId)
            val result = executeJob(job, db, firestoreRepo)
            if (result.isSuccess) {
                markEntitySyncedOrPurged(job, db)
                queueRepo.markCompleted(job.queueId)
                syncedAny = true
            } else {
                val errorMessage = result.exceptionOrNull()?.localizedMessage
                    ?: "Cloud sync failed"
                Log.w(TAG, "Sync failed for ${job.entityType}/${job.entityId}: $errorMessage")
                queueRepo.markFailed(job, errorMessage, System.currentTimeMillis())
                markEntityFailed(job, db)
                hadFailure = true
            }
        }

        if (syncedAny) {
            preferences.setLastSyncSuccessMillis(System.currentTimeMillis())
        }

        return if (hadFailure) Result.retry() else Result.success()
    }

    private suspend fun executeJob(
        job: SyncQueueEntity,
        db: LifeSyncDatabase,
        remote: FirestoreRepository
    ): kotlin.Result<Unit> {
        return try {
            val payload = if (job.payloadJson.isNotBlank()) JSONObject(job.payloadJson) else JSONObject()
            when (job.entityType) {
                SyncEntityType.FOOD -> when (job.operation) {
                    SyncOperation.UPSERT -> {
                        remote.upsertNutritionLogWithId(
                            docId = job.entityId,
                            title = payload.getString("title"),
                            mealType = MealType.fromRaw(payload.optString("mealType", MealType.BREAKFAST.name)),
                            calories = payload.optDouble("calories", 0.0),
                            proteinGrams = payload.optDoubleOrNull("proteinGrams"),
                            carbsGrams = payload.optDoubleOrNull("carbsGrams"),
                            fatGrams = payload.optDoubleOrNull("fatGrams"),
                            fiberGrams = payload.optDoubleOrNull("fiberGrams"),
                            servingSize = payload.optStringOrNull("servingSize"),
                            waterMl = null,
                            note = payload.optStringOrNull("note"),
                            recordedAtMillis = job.originalTimestampMillis
                        ).map { }
                    }
                    SyncOperation.DELETE -> remote.deleteNutritionLog(job.entityId)
                    else -> kotlin.Result.success(Unit)
                }

                SyncEntityType.WATER -> when (job.operation) {
                    SyncOperation.UPSERT -> {
                        remote.upsertNutritionLogWithId(
                            docId = job.entityId,
                            title = payload.getString("title"),
                            mealType = MealType.WATER,
                            calories = 0.0,
                            waterMl = payload.optDouble("amountMl", 0.0),
                            note = payload.optStringOrNull("note"),
                            recordedAtMillis = job.originalTimestampMillis
                        ).map { }
                    }
                    SyncOperation.DELETE -> remote.deleteNutritionLog(job.entityId)
                    else -> kotlin.Result.success(Unit)
                }

                SyncEntityType.SLEEP, SyncEntityType.HEART_RATE, SyncEntityType.HEALTH_METRIC -> when (job.operation) {
                    SyncOperation.UPSERT -> {
                        val metricType = HealthMetricType.fromRaw(
                            payload.optString(
                                "metricType",
                                if (job.entityType == SyncEntityType.SLEEP) HealthMetricType.SLEEP_HOURS.name
                                else HealthMetricType.HEART_RATE.name
                            )
                        )
                        remote.upsertHealthMetricWithId(
                            docId = job.entityId,
                            metricType = metricType,
                            value = payload.getDouble("value"),
                            secondaryValue = payload.optDoubleOrNull("secondaryValue"),
                            note = payload.optStringOrNull("note"),
                            source = DataSource.fromRaw(payload.optString("source", DataSource.PHONE_MANUAL.name)),
                            recordedAtMillis = job.originalTimestampMillis
                        ).map { }
                    }
                    SyncOperation.DELETE -> remote.deleteHealthMetric(job.entityId)
                    else -> kotlin.Result.success(Unit)
                }

                SyncEntityType.ACTIVITY -> when (job.operation) {
                    SyncOperation.UPSERT -> {
                        remote.upsertActivityLogWithId(
                            docId = job.entityId,
                            title = payload.getString("title"),
                            activityType = ActivityType.fromRaw(payload.optString("activityType", ActivityType.WALKING.name)),
                            durationMinutes = payload.optInt("durationMinutes", 1),
                            steps = payload.optIntOrNull("steps"),
                            distanceKm = payload.optDoubleOrNull("distanceKm"),
                            caloriesBurned = payload.optDoubleOrNull("caloriesBurned"),
                            source = DataSource.fromRaw(payload.optString("source", DataSource.PHONE_MANUAL.name)),
                            note = payload.optStringOrNull("note"),
                            recordedAtMillis = job.originalTimestampMillis
                        ).map { }
                    }
                    SyncOperation.DELETE -> remote.deleteActivityLog(job.entityId)
                    else -> kotlin.Result.success(Unit)
                }

                SyncEntityType.USER_SETTINGS -> {
                    val displayName = payload.optStringOrNull("displayName")
                    val lang = payload.optStringOrNull("preferredLanguage")?.let { AppLanguage.fromTag(it) }
                    val theme = payload.optStringOrNull("themeMode")?.let { ThemeMode.fromRaw(it) }
                    val unit = payload.optStringOrNull("unitSystem")?.let { UnitSystem.fromRaw(it) }
                    remote.updateUserProfilePreferences(
                        displayName = displayName,
                        preferredLanguage = lang,
                        themeMode = theme,
                        unitSystem = unit
                    )
                }

                else -> kotlin.Result.success(Unit)
            }
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    private suspend fun markEntitySyncedOrPurged(job: SyncQueueEntity, db: LifeSyncDatabase) {
        val isDelete = job.operation == SyncOperation.DELETE
        when (job.entityType) {
            SyncEntityType.FOOD -> {
                if (isDelete) {
                    db.foodEntryDao().purgeConfirmedDelete(job.entityId)
                    db.nutritionLogDao().deleteById(job.userId, job.entityId)
                } else {
                    db.foodEntryDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                    db.nutritionLogDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                }
            }
            SyncEntityType.WATER -> {
                if (isDelete) {
                    db.waterEntryDao().purgeConfirmedDelete(job.entityId)
                    db.nutritionLogDao().deleteById(job.userId, job.entityId)
                } else {
                    db.waterEntryDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                    db.nutritionLogDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                }
            }
            SyncEntityType.SLEEP -> {
                if (isDelete) {
                    db.sleepSessionDao().purgeConfirmedDelete(job.entityId)
                    db.healthMetricDao().deleteById(job.userId, job.entityId)
                } else {
                    db.sleepSessionDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                    db.healthMetricDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                }
            }
            SyncEntityType.HEART_RATE -> {
                if (isDelete) {
                    db.heartRateRecordDao().purgeConfirmedDelete(job.entityId)
                    db.healthMetricDao().deleteById(job.userId, job.entityId)
                } else {
                    db.heartRateRecordDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                    db.healthMetricDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                }
            }
            SyncEntityType.HEALTH_METRIC -> {
                if (isDelete) {
                    db.healthMetricDao().deleteById(job.userId, job.entityId)
                } else {
                    db.healthMetricDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                }
            }
            SyncEntityType.ACTIVITY -> {
                if (isDelete) {
                    db.activitySessionDao().purgeConfirmedDelete(job.entityId)
                    db.activityLogDao().deleteById(job.userId, job.entityId)
                } else {
                    db.activitySessionDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                    db.activityLogDao().updateSyncStatus(job.entityId, SyncStatus.SYNCED)
                }
            }
            SyncEntityType.USER_SETTINGS -> {
                db.userSettingsDao().updateSyncStatus(job.userId, SyncStatus.SYNCED)
            }
        }
    }

    private suspend fun markEntityFailed(job: SyncQueueEntity, db: LifeSyncDatabase) {
        if (job.operation == SyncOperation.DELETE) return
        when (job.entityType) {
            SyncEntityType.FOOD -> {
                db.foodEntryDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
                db.nutritionLogDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
            }
            SyncEntityType.WATER -> {
                db.waterEntryDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
                db.nutritionLogDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
            }
            SyncEntityType.SLEEP -> {
                db.sleepSessionDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
                db.healthMetricDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
            }
            SyncEntityType.HEART_RATE -> {
                db.heartRateRecordDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
                db.healthMetricDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
            }
            SyncEntityType.HEALTH_METRIC -> {
                db.healthMetricDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
            }
            SyncEntityType.ACTIVITY -> {
                db.activitySessionDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
                db.activityLogDao().updateSyncStatus(job.entityId, SyncStatus.FAILED)
            }
            SyncEntityType.USER_SETTINGS -> {
                db.userSettingsDao().updateSyncStatus(job.userId, SyncStatus.FAILED)
            }
        }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key) else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

    companion object {
        const val KEY_USER_ID = "user_id"
        private const val TAG = "LifeSyncWorker"
    }
}
