package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ActivityLogDao
import com.example.data.local.dao.ActivitySessionDao
import com.example.data.local.dao.AiMessageDao
import com.example.data.local.dao.DeviceInfoDao
import com.example.data.local.dao.FoodEntryDao
import com.example.data.local.dao.HealthMetricDao
import com.example.data.local.dao.HeartRateRecordDao
import com.example.data.local.dao.NutritionLogDao
import com.example.data.local.dao.SleepSessionDao
import com.example.data.local.dao.SyncQueueDao
import com.example.data.local.dao.UserSettingsDao
import com.example.data.local.dao.WaterEntryDao
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.ActivitySessionEntity
import com.example.data.local.entity.AiMessageEntity
import com.example.data.local.entity.DeviceInfoEntity
import com.example.data.local.entity.FoodEntryEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.HeartRateRecordEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SleepSessionEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.local.entity.WaterEntryEntity

@Database(
    entities = [
        // Existing v1 entities (preserved)
        HealthMetricEntity::class,
        NutritionLogEntity::class,
        ActivityLogEntity::class,
        AiMessageEntity::class,
        // Offline-first v2 entities
        FoodEntryEntity::class,
        WaterEntryEntity::class,
        SleepSessionEntity::class,
        HeartRateRecordEntity::class,
        ActivitySessionEntity::class,
        UserSettingsEntity::class,
        DeviceInfoEntity::class,
        SyncQueueEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LifeSyncDatabase : RoomDatabase() {
    abstract fun healthMetricDao(): HealthMetricDao
    abstract fun nutritionLogDao(): NutritionLogDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun aiMessageDao(): AiMessageDao

    abstract fun foodEntryDao(): FoodEntryDao
    abstract fun waterEntryDao(): WaterEntryDao
    abstract fun sleepSessionDao(): SleepSessionDao
    abstract fun heartRateRecordDao(): HeartRateRecordDao
    abstract fun activitySessionDao(): ActivitySessionDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun deviceInfoDao(): DeviceInfoDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: LifeSyncDatabase? = null

        /**
         * Explicit non-destructive migration from v1 to v2.
         * Preserves all existing v1 records and never drops unsynchronized local data.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `food_entries` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `mealType` TEXT NOT NULL,
                        `calories` REAL NOT NULL,
                        `proteinGrams` REAL,
                        `carbsGrams` REAL,
                        `fatGrams` REAL,
                        `note` TEXT,
                        `syncStatus` TEXT NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `deletedLocally` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_food_entries_userId_recordedAtMillis` ON `food_entries` (`userId`, `recordedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_food_entries_syncStatus` ON `food_entries` (`syncStatus`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_entries` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amountMl` REAL NOT NULL,
                        `note` TEXT,
                        `syncStatus` TEXT NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `deletedLocally` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_entries_userId_recordedAtMillis` ON `water_entries` (`userId`, `recordedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_entries_syncStatus` ON `water_entries` (`syncStatus`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sleep_sessions` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `durationHours` REAL NOT NULL,
                        `qualityScore` INTEGER,
                        `note` TEXT,
                        `source` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `deletedLocally` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sleep_sessions_userId_recordedAtMillis` ON `sleep_sessions` (`userId`, `recordedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sleep_sessions_syncStatus` ON `sleep_sessions` (`syncStatus`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `heart_rate_records` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `bpm` REAL NOT NULL,
                        `contextTag` TEXT,
                        `note` TEXT,
                        `source` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `deletedLocally` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_heart_rate_records_userId_recordedAtMillis` ON `heart_rate_records` (`userId`, `recordedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_heart_rate_records_syncStatus` ON `heart_rate_records` (`syncStatus`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `activity_sessions` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `steps` INTEGER,
                        `distanceKm` REAL,
                        `caloriesBurned` REAL,
                        `source` TEXT NOT NULL,
                        `note` TEXT,
                        `syncStatus` TEXT NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `deletedLocally` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_sessions_userId_recordedAtMillis` ON `activity_sessions` (`userId`, `recordedAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_sessions_syncStatus` ON `activity_sessions` (`syncStatus`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_settings` (
                        `userId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `preferredLanguage` TEXT NOT NULL,
                        `themeMode` TEXT NOT NULL,
                        `unitSystem` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `device_info` (
                        `deviceId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `manufacturer` TEXT NOT NULL,
                        `model` TEXT NOT NULL,
                        `osVersion` TEXT NOT NULL,
                        `appVersion` TEXT NOT NULL,
                        `deviceType` TEXT NOT NULL,
                        `lastActiveAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`deviceId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_queue` (
                        `queueId` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `maxRetries` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `originalTimestampMillis` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `nextRetryAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`queueId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_userId_status_nextRetryAtMillis` ON `sync_queue` (`userId`, `status`, `nextRetryAtMillis`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_queue_entityType_entityId` ON `sync_queue` (`entityType`, `entityId`)")
            }
        }

        /**
         * Explicit non-destructive migration from v2 to v3 adding fiber and serving size columns
         * for confirmed AI Food Scanner entries and manual meal logs.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `food_entries` ADD COLUMN `fiberGrams` REAL")
                db.execSQL("ALTER TABLE `food_entries` ADD COLUMN `servingSize` TEXT")
                db.execSQL("ALTER TABLE `nutrition_logs` ADD COLUMN `fiberGrams` REAL")
                db.execSQL("ALTER TABLE `nutrition_logs` ADD COLUMN `servingSize` TEXT")
            }
        }

        fun getInstance(context: Context): LifeSyncDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeSyncDatabase::class.java,
                    "lifesync_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
