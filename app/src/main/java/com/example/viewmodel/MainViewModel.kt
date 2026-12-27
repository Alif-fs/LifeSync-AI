package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.example.data.remote.UserProfileDto
import com.example.data.repository.LOCAL_GUEST_UID
import com.example.data.repository.LifeSyncRepository
import com.example.data.repository.SyncStatusSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ActionFeedback {
    data object Idle : ActionFeedback
    data class Success(val messageKey: String, val count: Int = 0) : ActionFeedback
    data class Error(val message: String) : ActionFeedback
}

class MainViewModel(
    private val userId: String,
    val isGuest: Boolean,
    private val userDisplayNameFallback: String,
    private val repository: LifeSyncRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val ownerUid: String = if (isGuest) LOCAL_GUEST_UID else userId

    private fun Throwable.unwrapFirestoreOrRethrow(): Throwable {
        val fsError = generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && this is CancellationException) throw this
        return fsError ?: this
    }

    val profileState: StateFlow<DataUiState<UserProfileDto?>> =
        repository.observeUserProfile(userId, isGuest)
            .map<UserProfileDto?, DataUiState<UserProfileDto?>> { profile ->
                if (!isGuest && profile != null) {
                    preferences.syncFromRemote(
                        themeMode = ThemeMode.fromRaw(profile.themeMode),
                        language = AppLanguage.fromTag(profile.preferredLanguage),
                        unitSystem = UnitSystem.fromRaw(profile.unitSystem)
                    )
                }
                DataUiState.Success(profile)
            }
            .catch { error ->
                val root = error.unwrapFirestoreOrRethrow()
                emit(DataUiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = if (isGuest) DataUiState.Success(null) else DataUiState.Loading
            )

    val healthMetricsState: StateFlow<DataUiState<List<HealthMetricDto>>> =
        repository.observeHealthMetrics(userId, isGuest)
            .map<List<HealthMetricDto>, DataUiState<List<HealthMetricDto>>> { DataUiState.Success(it) }
            .catch { error ->
                emit(DataUiState.Error(error.message ?: "Failed to load health metrics"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val nutritionLogsState: StateFlow<DataUiState<List<NutritionLogDto>>> =
        repository.observeNutritionLogs(userId, isGuest)
            .map<List<NutritionLogDto>, DataUiState<List<NutritionLogDto>>> { DataUiState.Success(it) }
            .catch { error ->
                emit(DataUiState.Error(error.message ?: "Failed to load nutrition logs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val activityLogsState: StateFlow<DataUiState<List<ActivityLogDto>>> =
        repository.observeActivityLogs(userId, isGuest)
            .map<List<ActivityLogDto>, DataUiState<List<ActivityLogDto>>> { DataUiState.Success(it) }
            .catch { error ->
                emit(DataUiState.Error(error.message ?: "Failed to load activity logs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val healthSyncStatusMap: StateFlow<Map<String, String>> =
        repository.observeHealthSyncStatusMap(ownerUid)
            .catch { emit(emptyMap()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyMap()
            )

    val nutritionSyncStatusMap: StateFlow<Map<String, String>> =
        repository.observeNutritionSyncStatusMap(ownerUid)
            .catch { emit(emptyMap()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyMap()
            )

    val activitySyncStatusMap: StateFlow<Map<String, String>> =
        repository.observeActivitySyncStatusMap(ownerUid)
            .catch { emit(emptyMap()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyMap()
            )

    val syncSummary: StateFlow<SyncStatusSummary> =
        repository.observeSyncSummary(ownerUid)
            .catch { emit(SyncStatusSummary()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = SyncStatusSummary()
            )

    val isBackgroundSyncRunning: StateFlow<Boolean> =
        if (isGuest) {
            MutableStateFlow(false).asStateFlow()
        } else {
            repository.observeIsBackgroundSyncRunning(userId)
                .catch { emit(false) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = false
                )
        }

    val cachedRecordCount: StateFlow<Int> =
        repository.observeCachedRecordCount(ownerUid)
            .catch { emit(0) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = 0
            )

    val localPendingCount: StateFlow<Int> =
        repository.observeLocalGuestRecordCount()
            .catch { emit(0) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = 0
            )

    private val _isSyncingGuestData = MutableStateFlow(false)
    val isSyncingGuestData: StateFlow<Boolean> = _isSyncingGuestData.asStateFlow()

    private val _showSignInSuggestionDialog = MutableStateFlow(false)
    val showSignInSuggestionDialog: StateFlow<Boolean> = _showSignInSuggestionDialog.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback>(ActionFeedback.Idle)
    val feedback: StateFlow<ActionFeedback> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            repository.captureDeviceInfo(ownerUid)
        }
        if (!isGuest) {
            migrateGuestDataAndEnsureProfile()
            startRemoteMirrors()
            repository.scheduleBackgroundSync(userId)
        }
    }

    private fun startRemoteMirrors() {
        viewModelScope.launch { repository.mirrorRemoteHealthMetrics(userId) }
        viewModelScope.launch { repository.mirrorRemoteNutritionLogs(userId) }
        viewModelScope.launch { repository.mirrorRemoteActivityLogs(userId) }
    }

    private fun migrateGuestDataAndEnsureProfile() {
        viewModelScope.launch {
            _isSyncingGuestData.value = true
            try {
                val result = repository.migrateLocalGuestDataToCloud(
                    cloudUid = userId,
                    fallbackDisplayName = userDisplayNameFallback,
                    preferences = preferences
                )
                result.onSuccess { count ->
                    if (count > 0) {
                        _feedback.value = ActionFeedback.Success("migrated", count = count)
                    }
                }
            } finally {
                _isSyncingGuestData.value = false
            }
        }
    }

    fun triggerSyncNow(retryFailed: Boolean = true) {
        if (isGuest) return
        viewModelScope.launch {
            repository.triggerManualSync(userId, retryFailed = retryFailed)
        }
    }

    private fun maybeSuggestSignInAfterLocalSave() {
        if (!isGuest) return
        val totalSaves = preferences.incrementGuestLogsSaved()
        if (totalSaves == 2 || (totalSaves > 2 && totalSaves % 6 == 0)) {
            _showSignInSuggestionDialog.value = true
        }
    }

    fun dismissSignInSuggestionDialog() {
        _showSignInSuggestionDialog.value = false
        preferences.markSignInSuggestionDismissed()
    }

    fun clearFeedback() {
        _feedback.value = ActionFeedback.Idle
    }

    fun addHealthMetric(
        metricType: HealthMetricType,
        value: Double,
        secondaryValue: Double? = null,
        note: String? = null,
        recordedAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val result = repository.addHealthMetric(
                uid = userId,
                isGuest = isGuest,
                metricType = metricType,
                value = value,
                secondaryValue = secondaryValue,
                note = note,
                recordedAtMillis = recordedAtMillis
            )
            _feedback.value = result.fold(
                onSuccess = {
                    maybeSuggestSignInAfterLocalSave()
                    ActionFeedback.Success(if (isGuest) "saved_local" else "saved_queued")
                },
                onFailure = { ActionFeedback.Error(it.localizedMessage ?: "Failed to save") }
            )
        }
    }

    fun deleteHealthMetric(metricId: String) {
        viewModelScope.launch {
            val result = repository.deleteHealthMetric(userId, isGuest, metricId)
            _feedback.value = result.fold(
                onSuccess = { ActionFeedback.Success("deleted") },
                onFailure = { ActionFeedback.Error(it.localizedMessage ?: "Failed to delete") }
            )
        }
    }

    fun addNutritionLog(
        title: String,
        mealType: MealType,
        calories: Double,
        proteinGrams: Double? = null,
        carbsGrams: Double? = null,
        fatGrams: Double? = null,
        fiberGrams: Double? = null,
        servingSize: String? = null,
        waterMl: Double? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            val result = repository.addNutritionLog(
                uid = userId,
                isGuest = isGuest,
                title = title,
                mealType = mealType,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                fiberGrams = fiberGrams,
                servingSize = servingSize,
                waterMl = waterMl,
                note = note
            )
            _feedback.value = result.fold(
                onSuccess = {
                    maybeSuggestSignInAfterLocalSave()
                    ActionFeedback.Success(if (isGuest) "saved_local" else "saved_queued")
                },
                onFailure = { ActionFeedback.Error(it.localizedMessage ?: "Failed to save") }
            )
        }
    }

    fun deleteNutritionLog(logId: String) {
        viewModelScope.launch {
            val result = repository.deleteNutritionLog(userId, isGuest, logId)
            _feedback.value = result.fold(
                onSuccess = { ActionFeedback.Success("deleted") },
                onFailure = { ActionFeedback.Error(it.localizedMessage ?: "Failed to delete") }
            )
        }
    }

    fun addActivityLog(
        title: String,
        activityType: ActivityType,
        durationMinutes: Int,
        steps: Int? = null,
        distanceKm: Double? = null,
        caloriesBurned: Double? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            val result = repository.addActivityLog(
                uid = userId,
                isGuest = isGuest,
                title = title,
                activityType = activityType,
                durationMinutes = durationMinutes,
                steps = steps,
                distanceKm = distanceKm,
                caloriesBurned = caloriesBurned,
                note = note
            )
            _feedback.value = result.fold(
                onSuccess = {
                    maybeSuggestSignInAfterLocalSave()
                    ActionFeedback.Success(if (isGuest) "saved_local" else "saved_queued")
                },
                onFailure = { ActionFeedback.Error(it.localizedMessage ?: "Failed to save") }
            )
        }
    }

    fun deleteActivityLog(logId: String) {
        viewModelScope.launch {
            val result = repository.deleteActivityLog(userId, isGuest, logId)
            _feedback.value = result.fold(
                onSuccess = { ActionFeedback.Success("deleted") },
                onFailure = { ActionFeedback.Error(it.localizedMessage ?: "Failed to delete") }
            )
        }
    }

    private fun currentDisplayName(): String = if (isGuest) {
        preferences.preferences.value.guestDisplayName
    } else {
        (profileState.value as? DataUiState.Success)?.data?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: userDisplayNameFallback
    }

    fun updateDisplayName(name: String) {
        val p = preferences.preferences.value
        if (isGuest) {
            preferences.setGuestDisplayName(name)
        }
        viewModelScope.launch {
            repository.updateProfilePreferences(
                uid = userId,
                isGuest = isGuest,
                currentDisplayName = name,
                currentLanguage = p.language,
                currentTheme = p.themeMode,
                currentUnits = p.unitSystem
            )
            _feedback.value = ActionFeedback.Success(if (isGuest) "saved_local" else "saved_queued")
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        preferences.setThemeMode(mode)
        val p = preferences.preferences.value
        viewModelScope.launch {
            repository.updateProfilePreferences(
                uid = userId,
                isGuest = isGuest,
                currentDisplayName = currentDisplayName().ifBlank { "LifeSync User" },
                currentLanguage = p.language,
                currentTheme = mode,
                currentUnits = p.unitSystem
            )
        }
    }

    fun updateLanguage(language: AppLanguage) {
        preferences.setLanguage(language)
        val p = preferences.preferences.value
        viewModelScope.launch {
            repository.updateProfilePreferences(
                uid = userId,
                isGuest = isGuest,
                currentDisplayName = currentDisplayName().ifBlank { "LifeSync User" },
                currentLanguage = language,
                currentTheme = p.themeMode,
                currentUnits = p.unitSystem
            )
        }
    }

    fun updateUnitSystem(unitSystem: UnitSystem) {
        preferences.setUnitSystem(unitSystem)
        val p = preferences.preferences.value
        viewModelScope.launch {
            repository.updateProfilePreferences(
                uid = userId,
                isGuest = isGuest,
                currentDisplayName = currentDisplayName().ifBlank { "LifeSync User" },
                currentLanguage = p.language,
                currentTheme = p.themeMode,
                currentUnits = unitSystem
            )
        }
    }

    fun buildUserContextSummary(): String {
        val healthList = (healthMetricsState.value as? DataUiState.Success)?.data.orEmpty()
        val nutritionList = (nutritionLogsState.value as? DataUiState.Success)?.data.orEmpty()
        val activityList = (activityLogsState.value as? DataUiState.Success)?.data.orEmpty()
        if (healthList.isEmpty() && nutritionList.isEmpty() && activityList.isEmpty()) {
            return "No health, nutrition, or activity entries have been recorded yet."
        }
        return buildString {
            append("Health entries: ${healthList.size}")
            healthList.firstOrNull()?.let { latest ->
                append(" (latest: ${latest.metricType}=${latest.value} ${latest.unit})")
            }
            append("; Nutrition entries: ${nutritionList.size}")
            if (nutritionList.isNotEmpty()) {
                append(" (total logged kcal=${nutritionList.sumOf { it.calories }.toInt()}, water ml=${nutritionList.sumOf { it.waterMl ?: 0.0 }.toInt()})")
            }
            append("; Activity sessions: ${activityList.size}")
            if (activityList.isNotEmpty()) {
                append(" (total logged min=${activityList.sumOf { it.durationMinutes }})")
            }
        }
    }
}
