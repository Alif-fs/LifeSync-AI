package com.example.data.backup

import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.AiMessageEntity
import com.example.data.local.entity.DeviceInfoEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.NutritionLogDto
import com.example.data.remote.UserProfileDto

enum class BackupStatusLevel {
    PROTECTED,
    PENDING,
    ATTENTION_NEEDED,
    OFFLINE,
    LOCAL_ONLY,
    BACKUP_RUNNING,
    RESTORE_RUNNING
}

data class BackupDashboardSnapshot(
    val statusLevel: BackupStatusLevel = BackupStatusLevel.LOCAL_ONLY,
    val isGuest: Boolean = true,
    val isOnline: Boolean = true,
    val localTotalRecords: Int = 0,
    val syncedRecords: Int = 0,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val aiMessageCount: Int = 0,
    val localPrivatePhotosCount: Int = 0,
    val lastBackupSuccessMillis: Long = 0L,
    val lastBackupRecordCount: Int = 0,
    val lastBackupDeviceLabel: String = "",
    val lastRestoreSuccessMillis: Long = 0L,
    val autoBackupEnabled: Boolean = true,
    val autoBackupWifiOnly: Boolean = false,
    val uploadPrivatePhotosConsent: Boolean = false,
    val cloudPhotoStorageAvailable: Boolean = false,
    val currentDeviceLabel: String = "",
    val lastErrorMessage: String? = null
)

data class BackupExecutionResult(
    val uploadedCount: Int = 0,
    val deletedRemoteCount: Int = 0,
    val skippedDuplicates: Int = 0,
    val skippedUnauthorizedOwner: Int = 0,
    val failedCount: Int = 0,
    val privatePhotosSkipped: Int = 0,
    val timestampMillis: Long = 0L,
    val lastError: String? = null
) {
    val isFullySuccessful: Boolean get() = failedCount == 0
}

data class RestoreExecutionResult(
    val restoredHealthCount: Int = 0,
    val restoredNutritionCount: Int = 0,
    val restoredActivityCount: Int = 0,
    val duplicatesSkipped: Int = 0,
    val preservedLocalUnsynced: Int = 0,
    val unauthorizedSkipped: Int = 0,
    val settingsRestored: Boolean = false,
    val timestampMillis: Long = 0L
) {
    val totalRestored: Int get() = restoredHealthCount + restoredNutritionCount + restoredActivityCount
}

data class PersonalDataBundle(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val appVersion: String = "",
    val deviceLabel: String = "",
    val privatePhotosIncluded: Boolean = false,
    val userSettings: UserSettingsEntity? = null,
    val healthMetrics: List<HealthMetricEntity> = emptyList(),
    val nutritionLogs: List<NutritionLogEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList(),
    val devices: List<DeviceInfoEntity> = emptyList(),
    val aiMessages: List<AiMessageEntity> = emptyList()
) {
    val totalRecords: Int get() = healthMetrics.size + nutritionLogs.size + activityLogs.size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class AccountDeletionResult(
    val cloudDeletedCount: Int = 0,
    val localRecordsCleared: Boolean = false,
    val privatePhotosCleared: Int = 0,
    val authAccountDeleted: Boolean = false,
    val requiresReauthentication: Boolean = false,
    val errorMessage: String? = null
)

data class BackupPlan<T>(
    val toUpload: List<T>,
    val skippedUnauthorized: Int,
    val skippedDuplicateIds: Int
)

data class RestoreMergePlan<T>(
    val toInsertLocally: List<T>,
    val duplicatesSkipped: Int,
    val preservedUnsyncedLocal: Int,
    val unauthorizedSkipped: Int
)

/**
 * Clean abstraction over Firestore cloud backup/restore operations so recovery logic
 * can be thoroughly verified in local JVM/Robolectric unit tests.
 */
interface BackupCloudGateway {
    suspend fun fetchProfile(): Result<UserProfileDto?>
    suspend fun fetchHealthMetrics(): Result<List<HealthMetricDto>>
    suspend fun fetchNutritionLogs(): Result<List<NutritionLogDto>>
    suspend fun fetchActivityLogs(): Result<List<ActivityLogDto>>
    suspend fun upsertHealthMetric(entity: HealthMetricEntity): Result<Unit>
    suspend fun upsertNutritionLog(entity: NutritionLogEntity): Result<Unit>
    suspend fun upsertActivityLog(entity: ActivityLogEntity): Result<Unit>
    suspend fun deleteHealthMetric(docId: String): Result<Unit>
    suspend fun deleteNutritionLog(docId: String): Result<Unit>
    suspend fun deleteActivityLog(docId: String): Result<Unit>
    suspend fun upsertSettings(settings: UserSettingsEntity): Result<Unit>
    suspend fun deleteAllUserCloudData(): Result<Int>
}
