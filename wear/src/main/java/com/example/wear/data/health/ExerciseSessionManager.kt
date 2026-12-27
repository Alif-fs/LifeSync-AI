package com.example.wear.data.health

import android.content.Context
import android.util.Log
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseState
import androidx.health.services.client.data.ExerciseTrackedStatus
import androidx.health.services.client.data.ExerciseUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlin.math.roundToInt

private const val TAG = "ExerciseSessionMgr"

data class ActiveExerciseState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val exerciseName: String = "",
    val startMillis: Long = 0L,
    val activeDurationSeconds: Long = 0L,
    val currentHeartRateBpm: Int? = null,
    val totalCalories: Double? = null,
    val totalDistanceMeters: Double? = null,
    val statusMessage: String? = null
)

data class CompletedExerciseSnapshot(
    val exerciseTypeName: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationSeconds: Long,
    val activeCalories: Double?,
    val distanceMeters: Double?,
    val avgHeartRateBpm: Int?,
    val maxHeartRateBpm: Int?
)

class ExerciseSessionManager(private val context: Context) {

    private val exerciseClient by lazy { HealthServices.getClient(context).exerciseClient }

    private val _state = MutableStateFlow(ActiveExerciseState())
    val state: StateFlow<ActiveExerciseState> = _state.asStateFlow()

    private val hrSamples = mutableListOf<Int>()
    private var callbackRegistered = false

    private val callback = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val exState = update.exerciseStateInfo.state
            val metrics = update.latestMetrics
            val hr = metrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value?.roundToInt()
            if (hr != null && hr > 0) hrSamples.add(hr)
            val calories = metrics.getData(DataType.CALORIES_TOTAL)?.total
            val distance = metrics.getData(DataType.DISTANCE_TOTAL)?.total
            val durationSec = update.activeDurationCheckpoint?.activeDuration?.seconds
                ?: _state.value.activeDurationSeconds

            _state.value = _state.value.copy(
                isActive = exState == ExerciseState.ACTIVE || exState == ExerciseState.USER_PAUSED || exState == ExerciseState.AUTO_PAUSED,
                isPaused = exState == ExerciseState.USER_PAUSED || exState == ExerciseState.AUTO_PAUSED,
                activeDurationSeconds = durationSec,
                currentHeartRateBpm = hr ?: _state.value.currentHeartRateBpm,
                totalCalories = calories ?: _state.value.totalCalories,
                totalDistanceMeters = distance ?: _state.value.totalDistanceMeters
            )
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) = Unit

        override fun onRegistered() {
            callbackRegistered = true
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e(TAG, "Exercise callback registration failed", throwable)
            _state.value = _state.value.copy(statusMessage = throwable.localizedMessage)
        }

        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) = Unit
    }

    suspend fun syncCurrentSessionState() {
        try {
            val info = exerciseClient.getCurrentExerciseInfoAsync().await()
            if (info.exerciseTrackedStatus == ExerciseTrackedStatus.OWNED_EXERCISE_IN_PROGRESS) {
                if (!callbackRegistered) {
                    exerciseClient.setUpdateCallback(callback)
                }
                _state.value = _state.value.copy(isActive = true)
            } else if (info.exerciseTrackedStatus == ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS) {
                _state.value = _state.value.copy(
                    isActive = false,
                    statusMessage = "Another app is currently tracking an exercise."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query current exercise info", e)
        }
    }

    suspend fun startExercise(option: SupportedExerciseOption): Result<Unit> {
        return try {
            hrSamples.clear()
            val dataTypes = buildSet<DataType<*, *>> {
                if (option.supportsHeartRate) add(DataType.HEART_RATE_BPM)
                if (option.supportsCalories) add(DataType.CALORIES_TOTAL)
                if (option.supportsDistance) add(DataType.DISTANCE_TOTAL)
            }
            val config = ExerciseConfig(
                exerciseType = option.type,
                dataTypes = dataTypes,
                isAutoPauseAndResumeEnabled = true,
                isGpsEnabled = false
            )
            exerciseClient.setUpdateCallback(callback)
            exerciseClient.startExerciseAsync(config).await()
            _state.value = ActiveExerciseState(
                isActive = true,
                isPaused = false,
                exerciseName = option.displayName,
                startMillis = System.currentTimeMillis(),
                activeDurationSeconds = 0L
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start exercise ${option.displayName}", e)
            Result.failure(e)
        }
    }

    suspend fun pauseExercise(): Result<Unit> = runCatching {
        exerciseClient.pauseExerciseAsync().await()
        _state.value = _state.value.copy(isPaused = true)
    }

    suspend fun resumeExercise(): Result<Unit> = runCatching {
        exerciseClient.resumeExerciseAsync().await()
        _state.value = _state.value.copy(isPaused = false)
    }

    suspend fun endExercise(): Result<CompletedExerciseSnapshot?> {
        val current = _state.value
        return try {
            exerciseClient.endExerciseAsync().await()
            runCatching { exerciseClient.clearUpdateCallbackAsync(callback).await() }
            callbackRegistered = false
            val endMillis = System.currentTimeMillis()
            val elapsedSec = if (current.activeDurationSeconds > 0L) {
                current.activeDurationSeconds
            } else {
                ((endMillis - current.startMillis) / 1000L).coerceAtLeast(1L)
            }
            val snapshot = if (current.startMillis > 0L) {
                CompletedExerciseSnapshot(
                    exerciseTypeName = current.exerciseName.ifBlank { "Workout" },
                    startMillis = current.startMillis,
                    endMillis = endMillis,
                    durationSeconds = elapsedSec,
                    activeCalories = current.totalCalories,
                    distanceMeters = current.totalDistanceMeters,
                    avgHeartRateBpm = if (hrSamples.isNotEmpty()) hrSamples.average().roundToInt() else null,
                    maxHeartRateBpm = hrSamples.maxOrNull()
                )
            } else null
            hrSamples.clear()
            _state.value = ActiveExerciseState()
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to end exercise", e)
            Result.failure(e)
        }
    }
}
