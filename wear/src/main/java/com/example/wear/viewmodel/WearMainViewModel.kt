package com.example.wear.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wear.LifeSyncWearApp
import com.example.wear.data.datalayer.ConnectionState
import com.example.wear.data.datalayer.WearSyncWorker
import com.example.wear.data.health.ActiveExerciseState
import com.example.wear.data.health.HealthCapabilitiesState
import com.example.wear.data.health.HeartRateMeasureEvent
import com.example.wear.data.health.SupportedExerciseOption
import com.example.wear.data.local.WearDayKey
import com.example.wear.data.local.WearExerciseSessionEntity
import com.example.wear.data.local.WearHeartRateEntity
import com.example.wear.data.local.WearHydrationEntryEntity
import com.example.wear.data.local.WearSettingsEntity
import com.example.wear.data.local.WearSleepSummaryEntity
import com.example.wear.data.local.WearStepRecordEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class HeartRateMeasureUiState(
    val isMeasuring: Boolean = false,
    val liveBpm: Int? = null,
    val liveAccuracy: String? = null,
    val statusText: String? = null,
    val timedOut: Boolean = false
)

class WearMainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LifeSyncWearApp
    private val localRepo = app.healthLocalRepository
    private val syncQueue = app.syncQueueRepository
    private val prefsRepo = app.preferencesRepository
    private val healthMgr = app.healthServicesManager
    private val hrMgr = app.heartRateMeasureManager
    private val exerciseMgr = app.exerciseSessionManager
    private val dataLayerMgr = app.dataLayerManager

    val settings: StateFlow<WearSettingsEntity> = prefsRepo.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WearSettingsEntity())

    val latestHeartRate: StateFlow<WearHeartRateEntity?> = localRepo.observeLatestHeartRate()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val recentHeartRates: StateFlow<List<WearHeartRateEntity>> = localRepo.observeRecentHeartRates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todaySteps: StateFlow<WearStepRecordEntity?> = localRepo.observeTodaySteps(WearDayKey.today())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val stepHistory: StateFlow<List<WearStepRecordEntity>> = localRepo.observeStepHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentExercises: StateFlow<List<WearExerciseSessionEntity>> = localRepo.observeRecentExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val latestSleep: StateFlow<WearSleepSummaryEntity?> = localRepo.observeLatestSleep()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val todayHydrationMl: StateFlow<Int> = localRepo.observeTodayHydrationMl(WearDayKey.today())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val todayHydrationEntries: StateFlow<List<WearHydrationEntryEntity>> =
        localRepo.observeTodayHydrationEntries(WearDayKey.today())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendingSyncCount: StateFlow<Int> = syncQueue.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val failedSyncCount: StateFlow<Int> = syncQueue.observeFailedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val lastSyncError: StateFlow<String?> = syncQueue.observeLastError()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val connectionState: StateFlow<ConnectionState> = dataLayerMgr.connectionState
    val activeExercise: StateFlow<ActiveExerciseState> = exerciseMgr.state

    private val _capabilities = MutableStateFlow(HealthCapabilitiesState())
    val capabilities: StateFlow<HealthCapabilitiesState> = _capabilities.asStateFlow()

    private val _hrMeasureState = MutableStateFlow(HeartRateMeasureUiState())
    val hrMeasureState: StateFlow<HeartRateMeasureUiState> = _hrMeasureState.asStateFlow()

    private val _activeTimerTickSeconds = MutableStateFlow(0L)
    val activeTimerTickSeconds: StateFlow<Long> = _activeTimerTickSeconds.asStateFlow()

    private val _workoutMessage = MutableStateFlow<String?>(null)
    val workoutMessage: StateFlow<String?> = _workoutMessage.asStateFlow()

    private var hrMeasureJob: Job? = null
    private var timerJob: Job? = null

    init {
        refreshCapabilitiesAndConnection()
        viewModelScope.launch {
            exerciseMgr.syncCurrentSessionState()
        }
    }

    fun refreshCapabilitiesAndConnection() {
        viewModelScope.launch {
            val caps = healthMgr.detectCapabilities()
            _capabilities.value = caps
            if (settings.value.passiveTrackingEnabled && caps.healthServicesAvailable) {
                healthMgr.registerPassiveMonitoring(caps)
            }
        }
        viewModelScope.launch {
            dataLayerMgr.refreshConnectionStatus()
        }
    }

    fun onPermissionsChanged() {
        refreshCapabilitiesAndConnection()
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            prefsRepo.setDarkTheme(!settings.value.darkThemeEnabled)
        }
    }

    fun togglePassiveTracking() {
        viewModelScope.launch {
            val next = !settings.value.passiveTrackingEnabled
            prefsRepo.setPassiveTracking(next)
            if (next) {
                val caps = healthMgr.detectCapabilities()
                _capabilities.value = caps
                healthMgr.registerPassiveMonitoring(caps)
            } else {
                healthMgr.unregisterPassiveMonitoring()
            }
        }
    }

    fun startHeartRateMeasurement() {
        if (hrMeasureJob?.isActive == true) return
        val caps = _capabilities.value
        if (!caps.hasBodySensorsPermission || !caps.supportsHeartRateMeasure) {
            _hrMeasureState.value = HeartRateMeasureUiState(
                isMeasuring = false,
                statusText = if (!caps.hasBodySensorsPermission) "Permission required" else "Not supported"
            )
            return
        }

        hrMeasureJob = viewModelScope.launch {
            var latestReading: HeartRateMeasureEvent.Reading? = null
            _hrMeasureState.value = HeartRateMeasureUiState(
                isMeasuring = true,
                statusText = "Acquiring signal…"
            )
            // Battery-conscious cap: auto-stop after 45 seconds
            val completedNormally = withTimeoutOrNull(45_000L) {
                hrMgr.measureHeartRate().collect { event ->
                    when (event) {
                        HeartRateMeasureEvent.Acquiring -> {
                            _hrMeasureState.value = _hrMeasureState.value.copy(
                                isMeasuring = true,
                                statusText = "Acquiring signal…"
                            )
                        }
                        HeartRateMeasureEvent.Unavailable -> {
                            _hrMeasureState.value = _hrMeasureState.value.copy(
                                isMeasuring = true,
                                statusText = "Sensor off wrist or unavailable"
                            )
                        }
                        is HeartRateMeasureEvent.Reading -> {
                            latestReading = event
                            _hrMeasureState.value = HeartRateMeasureUiState(
                                isMeasuring = true,
                                liveBpm = event.bpm,
                                liveAccuracy = event.accuracyLabel,
                                statusText = "Reading (${event.accuracyLabel})"
                            )
                        }
                        is HeartRateMeasureEvent.Error -> {
                            _hrMeasureState.value = HeartRateMeasureUiState(
                                isMeasuring = false,
                                statusText = event.message
                            )
                        }
                    }
                }
                true
            } ?: false

            if (latestReading != null) {
                val r = latestReading!!
                localRepo.saveHeartRate(
                    bpm = r.bpm,
                    accuracy = r.accuracyLabel,
                    source = "Health Services (on-demand)",
                    recordedAtMillis = r.timestampMillis
                )
                WearSyncWorker.enqueueDeferredSync(app)
            }
            _hrMeasureState.value = _hrMeasureState.value.copy(
                isMeasuring = false,
                timedOut = !completedNormally,
                statusText = if (latestReading != null) "Reading saved offline" else "Stopped to save battery"
            )
        }
    }

    fun stopHeartRateMeasurement() {
        val currentLive = _hrMeasureState.value.liveBpm
        val currentAcc = _hrMeasureState.value.liveAccuracy ?: "UNKNOWN"
        hrMeasureJob?.cancel()
        hrMeasureJob = null
        viewModelScope.launch {
            if (currentLive != null && currentLive > 0) {
                localRepo.saveHeartRate(
                    bpm = currentLive,
                    accuracy = currentAcc,
                    source = "Health Services (on-demand)"
                )
                WearSyncWorker.enqueueDeferredSync(app)
            }
            _hrMeasureState.value = _hrMeasureState.value.copy(
                isMeasuring = false,
                statusText = if (currentLive != null) "Reading saved offline" else null
            )
        }
    }

    fun startWorkout(option: SupportedExerciseOption) {
        viewModelScope.launch {
            _workoutMessage.value = null
            val result = exerciseMgr.startExercise(option)
            result.fold(
                onSuccess = { startTimer() },
                onFailure = { e -> _workoutMessage.value = e.localizedMessage ?: "Unable to start workout" }
            )
        }
    }

    fun pauseWorkout() {
        viewModelScope.launch { exerciseMgr.pauseExercise() }
    }

    fun resumeWorkout() {
        viewModelScope.launch { exerciseMgr.resumeExercise() }
    }

    fun endWorkout() {
        timerJob?.cancel()
        timerJob = null
        viewModelScope.launch {
            val result = exerciseMgr.endExercise()
            result.fold(
                onSuccess = { snapshot ->
                    if (snapshot != null) {
                        localRepo.saveExerciseSession(
                            exerciseTypeName = snapshot.exerciseTypeName,
                            startMillis = snapshot.startMillis,
                            endMillis = snapshot.endMillis,
                            durationSeconds = snapshot.durationSeconds,
                            activeCalories = snapshot.activeCalories,
                            distanceMeters = snapshot.distanceMeters,
                            avgHeartRateBpm = snapshot.avgHeartRateBpm,
                            maxHeartRateBpm = snapshot.maxHeartRateBpm,
                            source = "Health Services (watch)"
                        )
                        _workoutMessage.value = "Saved offline & queued"
                        WearSyncWorker.enqueueDeferredSync(app)
                    }
                    _activeTimerTickSeconds.value = 0L
                },
                onFailure = { e ->
                    _workoutMessage.value = e.localizedMessage ?: "Error ending session"
                }
            )
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val st = exerciseMgr.state.value
                if (!st.isActive) break
                if (!st.isPaused) {
                    _activeTimerTickSeconds.value = maxOf(
                        st.activeDurationSeconds,
                        _activeTimerTickSeconds.value + 1L
                    )
                }
            }
        }
    }

    fun addHydration(amountMl: Int) {
        viewModelScope.launch {
            localRepo.addHydrationEntry(amountMl = amountMl)
            WearSyncWorker.enqueueDeferredSync(app, delaySeconds = 5L)
        }
    }

    fun undoHydrationEntry(id: String) {
        viewModelScope.launch {
            localRepo.deleteHydrationEntry(id)
            WearSyncWorker.enqueueDeferredSync(app, delaySeconds = 5L)
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            dataLayerMgr.syncPendingQueue()
        }
    }

    fun retryFailedSync() {
        viewModelScope.launch {
            syncQueue.resetFailed()
            dataLayerMgr.syncPendingQueue()
        }
    }

    override fun onCleared() {
        hrMeasureJob?.cancel()
        timerJob?.cancel()
        super.onCleared()
    }
}
