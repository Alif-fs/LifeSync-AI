package com.example.wear.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object WearSyncStatus {
    const val PENDING = "PENDING"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

object WearSyncEntityType {
    const val HEART_RATE = "HEART_RATE"
    const val STEPS = "STEPS"
    const val EXERCISE = "EXERCISE"
    const val SLEEP = "SLEEP"
    const val HYDRATION = "HYDRATION"
}

object WearSyncOperation {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}

@Entity(tableName = "wear_heart_rate")
data class WearHeartRateEntity(
    @PrimaryKey val id: String,
    val bpm: Int,
    val accuracy: String,
    val source: String,
    val recordedAtMillis: Long,
    val syncStatus: String = WearSyncStatus.PENDING
)

@Entity(
    tableName = "wear_steps",
    indices = [Index(value = ["dayKey"], unique = true)]
)
data class WearStepRecordEntity(
    @PrimaryKey val id: String,
    val dayKey: String,
    val steps: Long,
    val windowStartMillis: Long,
    val windowEndMillis: Long,
    val source: String,
    val recordedAtMillis: Long,
    val syncStatus: String = WearSyncStatus.PENDING
)

@Entity(tableName = "wear_exercise_sessions")
data class WearExerciseSessionEntity(
    @PrimaryKey val id: String,
    val exerciseTypeName: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationSeconds: Long,
    val activeCalories: Double?,
    val distanceMeters: Double?,
    val avgHeartRateBpm: Int?,
    val maxHeartRateBpm: Int?,
    val source: String,
    val syncStatus: String = WearSyncStatus.PENDING
)

@Entity(tableName = "wear_sleep_summaries")
data class WearSleepSummaryEntity(
    @PrimaryKey val id: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationMinutes: Int,
    val deepMinutes: Int?,
    val lightMinutes: Int?,
    val remMinutes: Int?,
    val awakeMinutes: Int?,
    val source: String,
    val receivedAtMillis: Long
)

@Entity(tableName = "wear_hydration_entries")
data class WearHydrationEntryEntity(
    @PrimaryKey val id: String,
    val dayKey: String,
    val amountMl: Int,
    val recordedAtMillis: Long,
    val deletedLocally: Boolean = false,
    val syncStatus: String = WearSyncStatus.PENDING
)

@Entity(
    tableName = "wear_sync_queue",
    indices = [Index(value = ["entityType", "entityId"], unique = true)]
)
data class WearSyncQueueEntity(
    @PrimaryKey val queueId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val status: String = WearSyncStatus.PENDING,
    val retryCount: Int = 0,
    val maxRetries: Int = 6,
    val lastError: String? = null,
    val originalTimestampMillis: Long,
    val createdAtMillis: Long,
    val nextRetryAtMillis: Long = 0L
)

@Entity(tableName = "wear_settings")
data class WearSettingsEntity(
    @PrimaryKey val id: String = SINGLETON_ID,
    val darkThemeEnabled: Boolean = true,
    val passiveTrackingEnabled: Boolean = true,
    val dailyStepGoal: Long = 8000L,
    val dailyWaterGoalMl: Int = 2500,
    val lastSyncedAtMillis: Long? = null,
    val lastPhoneNodeId: String? = null,
    val lastPhoneNodeName: String? = null
) {
    companion object {
        const val SINGLETON_ID = "local"
    }
}
