package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStatus {
    const val PENDING = "PENDING"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

object SyncEntityType {
    const val FOOD = "FOOD"
    const val WATER = "WATER"
    const val SLEEP = "SLEEP"
    const val HEART_RATE = "HEART_RATE"
    const val HEALTH_METRIC = "HEALTH_METRIC"
    const val ACTIVITY = "ACTIVITY"
    const val USER_SETTINGS = "USER_SETTINGS"
}

object SyncOperation {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}

@Entity(
    tableName = "food_entries",
    indices = [Index(value = ["userId", "recordedAtMillis"]), Index(value = ["syncStatus"])]
)
data class FoodEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val mealType: String,
    val calories: Double,
    val proteinGrams: Double? = null,
    val carbsGrams: Double? = null,
    val fatGrams: Double? = null,
    val fiberGrams: Double? = null,
    val servingSize: String? = null,
    val note: String? = null,
    val syncStatus: String = SyncStatus.PENDING,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedLocally: Boolean = false
)

@Entity(
    tableName = "water_entries",
    indices = [Index(value = ["userId", "recordedAtMillis"]), Index(value = ["syncStatus"])]
)
data class WaterEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val amountMl: Double,
    val note: String? = null,
    val syncStatus: String = SyncStatus.PENDING,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedLocally: Boolean = false
)

@Entity(
    tableName = "sleep_sessions",
    indices = [Index(value = ["userId", "recordedAtMillis"]), Index(value = ["syncStatus"])]
)
data class SleepSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val durationHours: Double,
    val qualityScore: Int? = null,
    val note: String? = null,
    val source: String = "PHONE_MANUAL",
    val syncStatus: String = SyncStatus.PENDING,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedLocally: Boolean = false
)

@Entity(
    tableName = "heart_rate_records",
    indices = [Index(value = ["userId", "recordedAtMillis"]), Index(value = ["syncStatus"])]
)
data class HeartRateRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bpm: Double,
    val contextTag: String? = null,
    val note: String? = null,
    val source: String = "PHONE_MANUAL",
    val syncStatus: String = SyncStatus.PENDING,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedLocally: Boolean = false
)

@Entity(
    tableName = "activity_sessions",
    indices = [Index(value = ["userId", "recordedAtMillis"]), Index(value = ["syncStatus"])]
)
data class ActivitySessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val activityType: String,
    val durationMinutes: Int,
    val steps: Int? = null,
    val distanceKm: Double? = null,
    val caloriesBurned: Double? = null,
    val source: String = "PHONE_MANUAL",
    val note: String? = null,
    val syncStatus: String = SyncStatus.PENDING,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedLocally: Boolean = false
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val preferredLanguage: String,
    val themeMode: String,
    val unitSystem: String,
    val syncStatus: String = SyncStatus.PENDING,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "device_info")
data class DeviceInfoEntity(
    @PrimaryKey val deviceId: String,
    val userId: String,
    val manufacturer: String,
    val model: String,
    val osVersion: String,
    val appVersion: String,
    val deviceType: String = "PHONE",
    val lastActiveAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sync_queue",
    indices = [
        Index(value = ["userId", "status", "nextRetryAtMillis"]),
        Index(value = ["entityType", "entityId"], unique = true)
    ]
)
data class SyncQueueEntity(
    @PrimaryKey val queueId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val userId: String,
    val payloadJson: String,
    val status: String = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val maxRetries: Int = 5,
    val lastError: String? = null,
    val originalTimestampMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val nextRetryAtMillis: Long = 0L
)
