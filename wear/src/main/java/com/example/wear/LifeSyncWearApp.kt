package com.example.wear

import android.app.Application
import com.example.wear.data.datalayer.WearDataLayerManager
import com.example.wear.data.health.ExerciseSessionManager
import com.example.wear.data.health.HealthServicesManager
import com.example.wear.data.health.HeartRateMeasureManager
import com.example.wear.data.local.WearDatabase
import com.example.wear.data.local.WearHealthLocalRepository
import com.example.wear.data.local.WearPreferencesRepository
import com.example.wear.data.local.WearSyncQueueRepository

class LifeSyncWearApp : Application() {
    val database: WearDatabase by lazy { WearDatabase.getInstance(this) }
    val syncQueueRepository: WearSyncQueueRepository by lazy { WearSyncQueueRepository(database) }
    val healthLocalRepository: WearHealthLocalRepository by lazy {
        WearHealthLocalRepository(database, syncQueueRepository)
    }
    val preferencesRepository: WearPreferencesRepository by lazy { WearPreferencesRepository(database) }
    val healthServicesManager: HealthServicesManager by lazy { HealthServicesManager(this) }
    val heartRateMeasureManager: HeartRateMeasureManager by lazy { HeartRateMeasureManager(this) }
    val exerciseSessionManager: ExerciseSessionManager by lazy { ExerciseSessionManager(this) }
    val dataLayerManager: WearDataLayerManager by lazy {
        WearDataLayerManager(this, syncQueueRepository, preferencesRepository)
    }
}
