package com.example.wear.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WearHeartRateEntity::class,
        WearStepRecordEntity::class,
        WearExerciseSessionEntity::class,
        WearSleepSummaryEntity::class,
        WearHydrationEntryEntity::class,
        WearSyncQueueEntity::class,
        WearSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WearDatabase : RoomDatabase() {
    abstract fun heartRateDao(): WearHeartRateDao
    abstract fun stepsDao(): WearStepsDao
    abstract fun exerciseDao(): WearExerciseDao
    abstract fun sleepDao(): WearSleepDao
    abstract fun hydrationDao(): WearHydrationDao
    abstract fun syncQueueDao(): WearSyncQueueDao
    abstract fun settingsDao(): WearSettingsDao

    companion object {
        private const val DATABASE_NAME = "lifesync_wear.db"

        @Volatile
        private var instance: WearDatabase? = null

        fun getInstance(context: Context): WearDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WearDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}
