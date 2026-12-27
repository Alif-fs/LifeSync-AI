package com.example.wear.data.health

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.PassiveListenerConfig
import androidx.health.services.client.data.UserActivityState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.guava.await

private const val TAG = "HealthServicesManager"

class HealthServicesManager(private val context: Context) {

    private val preferredExercises = listOf(
        ExerciseType.WALKING to "Walking",
        ExerciseType.RUNNING to "Running",
        ExerciseType.BIKING to "Cycling",
        ExerciseType.WORKOUT to "Workout",
        ExerciseType.HIKING to "Hiking",
        ExerciseType.YOGA to "Yoga",
        ExerciseType.STRENGTH_TRAINING to "Strength"
    )

    fun hasBodySensorsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.BODY_SENSORS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasActivityRecognitionPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun detectCapabilities(): HealthCapabilitiesState {
        val hasBodySensors = hasBodySensorsPermission()
        val hasActivityRec = hasActivityRecognitionPermission()
        return try {
            val client = HealthServices.getClient(context)
            val measureCaps = client.measureClient.getCapabilitiesAsync().await()
            val passiveCaps = client.passiveMonitoringClient.getCapabilitiesAsync().await()
            val exerciseCaps = client.exerciseClient.getCapabilitiesAsync().await()

            val supportsHrMeasure = DataType.HEART_RATE_BPM in measureCaps.supportedDataTypesMeasure
            val supportsSteps = DataType.STEPS_DAILY in passiveCaps.supportedDataTypesPassiveMonitoring
            val supportsPassiveHr = DataType.HEART_RATE_BPM in passiveCaps.supportedDataTypesPassiveMonitoring
            val supportsSleepState = UserActivityState.USER_ACTIVITY_ASLEEP in passiveCaps.supportedUserActivityStates

            val supportedOptions = preferredExercises.mapNotNull { (type, label) ->
                if (type in exerciseCaps.supportedExerciseTypes) {
                    val typeCaps = exerciseCaps.getExerciseTypeCapabilities(type)
                    val dt = typeCaps.supportedDataTypes
                    SupportedExerciseOption(
                        type = type,
                        displayName = label,
                        supportsHeartRate = DataType.HEART_RATE_BPM in dt,
                        supportsCalories = DataType.CALORIES_TOTAL in dt,
                        supportsDistance = DataType.DISTANCE_TOTAL in dt
                    )
                } else null
            }

            HealthCapabilitiesState(
                checked = true,
                healthServicesAvailable = true,
                supportsHeartRateMeasure = supportsHrMeasure,
                supportsDailyStepsPassive = supportsSteps,
                supportsPassiveHeartRate = supportsPassiveHr,
                supportsUserActivityState = supportsSleepState,
                supportedExercises = supportedOptions,
                hasBodySensorsPermission = hasBodySensors,
                hasActivityRecognitionPermission = hasActivityRec,
                statusNote = null,
                checkedAtMillis = System.currentTimeMillis()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Health Services unavailable or failed capability query", e)
            HealthCapabilitiesState(
                checked = true,
                healthServicesAvailable = false,
                hasBodySensorsPermission = hasBodySensors,
                hasActivityRecognitionPermission = hasActivityRec,
                statusNote = e.localizedMessage ?: "Health Services unavailable on this device",
                checkedAtMillis = System.currentTimeMillis()
            )
        }
    }

    suspend fun registerPassiveMonitoring(capabilities: HealthCapabilitiesState): Result<Unit> {
        if (!capabilities.healthServicesAvailable) {
            return Result.failure(IllegalStateException("Health Services unavailable"))
        }
        val dataTypes = buildSet {
            if (capabilities.supportsDailyStepsPassive && hasActivityRecognitionPermission()) {
                add(DataType.STEPS_DAILY)
            }
            if (capabilities.supportsPassiveHeartRate && hasBodySensorsPermission()) {
                add(DataType.HEART_RATE_BPM)
            }
        }
        val requestUserActivity = capabilities.supportsUserActivityState && hasActivityRecognitionPermission()
        if (dataTypes.isEmpty() && !requestUserActivity) {
            return Result.failure(IllegalStateException("No permitted passive health types available"))
        }
        return try {
            val config = PassiveListenerConfig.builder()
                .setDataTypes(dataTypes)
                .setShouldUserActivityInfoBeRequested(requestUserActivity)
                .build()
            HealthServices.getClient(context)
                .passiveMonitoringClient
                .setPassiveListenerServiceAsync(PassiveDataService::class.java, config)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register passive monitoring", e)
            Result.failure(e)
        }
    }

    suspend fun unregisterPassiveMonitoring(): Result<Unit> {
        return try {
            HealthServices.getClient(context)
                .passiveMonitoringClient
                .clearPassiveListenerServiceAsync()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear passive monitoring", e)
            Result.failure(e)
        }
    }
}
