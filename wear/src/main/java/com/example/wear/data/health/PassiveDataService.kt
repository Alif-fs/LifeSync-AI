package com.example.wear.data.health

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.health.services.client.PassiveListenerService
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.UserActivityInfo
import androidx.health.services.client.data.UserActivityState
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.wear.LifeSyncWearApp
import com.example.wear.data.local.WearSleepSummaryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import kotlin.math.roundToInt

private const val TAG = "PassiveDataService"

class PassiveDataService : PassiveListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sleepStartedAtMillis: Long? = null

    override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
        val app = application as? LifeSyncWearApp ?: return
        val bootInstant = Instant.ofEpochMilli(System.currentTimeMillis() - SystemClock.elapsedRealtime())

        serviceScope.launch {
            try {
                // Daily steps from Health Services
                val stepPoints = dataPoints.getData(DataType.STEPS_DAILY)
                val latestSteps = stepPoints.maxByOrNull { it.endDurationFromBoot }
                if (latestSteps != null) {
                    app.healthLocalRepository.saveDailySteps(
                        steps = latestSteps.value,
                        windowStartMillis = latestSteps.getStartInstant(bootInstant).toEpochMilli(),
                        windowEndMillis = latestSteps.getEndInstant(bootInstant).toEpochMilli(),
                        source = "Health Services (watch)",
                        recordedAtMillis = latestSteps.getEndInstant(bootInstant).toEpochMilli()
                    )
                }

                // Passive heart rate batches when available
                val hrPoints = dataPoints.getData(DataType.HEART_RATE_BPM)
                val latestHr = hrPoints.maxByOrNull { it.timeDurationFromBoot }
                if (latestHr != null && latestHr.value > 0.0) {
                    app.healthLocalRepository.saveHeartRate(
                        bpm = latestHr.value.roundToInt(),
                        accuracy = latestHr.accuracy?.toString() ?: "PASSIVE",
                        source = "Health Services (passive)",
                        recordedAtMillis = latestHr.getTimeInstant(bootInstant).toEpochMilli()
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error persisting passive Health Services batch", e)
            }
        }
    }

    override fun onUserActivityInfoReceived(info: UserActivityInfo) {
        val app = application as? LifeSyncWearApp ?: return
        val eventMillis = info.stateChangeTime.toEpochMilli()
        if (info.userActivityState == UserActivityState.USER_ACTIVITY_ASLEEP) {
            sleepStartedAtMillis = eventMillis
        } else {
            val start = sleepStartedAtMillis
            if (start != null && eventMillis > start) {
                val minutes = ((eventMillis - start) / 60_000L).toInt()
                sleepStartedAtMillis = null
                if (minutes >= 15) {
                    serviceScope.launch {
                        app.healthLocalRepository.upsertSleepSummaryFromSource(
                            WearSleepSummaryEntity(
                                id = UUID.randomUUID().toString(),
                                startMillis = start,
                                endMillis = eventMillis,
                                durationMinutes = minutes,
                                deepMinutes = null,
                                lightMinutes = null,
                                remMinutes = null,
                                awakeMinutes = null,
                                source = "Watch activity state",
                                receivedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        }
    }
}

class StartupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<RegisterPassiveDataWorker>().build()
        )
    }
}

class RegisterPassiveDataWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? LifeSyncWearApp ?: return Result.success()
        val settings = app.preferencesRepository.get()
        if (!settings.passiveTrackingEnabled) return Result.success()
        val caps = app.healthServicesManager.detectCapabilities()
        if (caps.healthServicesAvailable) {
            app.healthServicesManager.registerPassiveMonitoring(caps)
        }
        return Result.success()
    }
}
