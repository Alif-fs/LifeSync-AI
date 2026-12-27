package com.example.core.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    BENGALI("bn");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: ENGLISH
    }
}

enum class UnitSystem {
    METRIC,
    IMPERIAL;

    companion object {
        fun fromRaw(raw: String?): UnitSystem =
            entries.firstOrNull { it.name == raw } ?: METRIC
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val guestDisplayName: String = "",
    val lastSignInPromptDismissedAt: Long = 0L,
    val guestLogsSavedCount: Int = 0,
    val lastSyncSuccessMillis: Long = 0L,
    val autoBackupEnabled: Boolean = true,
    val autoBackupWifiOnly: Boolean = false,
    val uploadPrivatePhotosConsent: Boolean = false,
    val sleepGoalHours: Float = 8.0f,
    val activeSleepStartMillis: Long = 0L,
    val noFapStartMillis: Long = 0L,
    val noFapBestDays: Int = 0,
    val noFapResetCount: Int = 0
)

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun loadPreferences(): UserPreferences = UserPreferences(
        themeMode = ThemeMode.fromRaw(prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)),
        language = AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.tag)),
        unitSystem = UnitSystem.fromRaw(prefs.getString(KEY_UNIT_SYSTEM, UnitSystem.METRIC.name)),
        guestDisplayName = prefs.getString(KEY_GUEST_DISPLAY_NAME, "").orEmpty(),
        lastSignInPromptDismissedAt = prefs.getLong(KEY_LAST_PROMPT_DISMISSED, 0L),
        guestLogsSavedCount = prefs.getInt(KEY_GUEST_LOGS_SAVED, 0),
        lastSyncSuccessMillis = prefs.getLong(KEY_LAST_SYNC_SUCCESS, 0L),
        autoBackupEnabled = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, true),
        autoBackupWifiOnly = prefs.getBoolean(KEY_AUTO_BACKUP_WIFI_ONLY, false),
        uploadPrivatePhotosConsent = prefs.getBoolean(KEY_UPLOAD_PRIVATE_PHOTOS_CONSENT, false),
        sleepGoalHours = prefs.getFloat(KEY_SLEEP_GOAL_HOURS, 8.0f).coerceIn(5.0f, 11.0f),
        activeSleepStartMillis = prefs.getLong(KEY_ACTIVE_SLEEP_START, 0L),
        noFapStartMillis = prefs.getLong(KEY_NOFAP_START_MILLIS, 0L),
        noFapBestDays = prefs.getInt(KEY_NOFAP_BEST_DAYS, 0).coerceAtLeast(0),
        noFapResetCount = prefs.getInt(KEY_NOFAP_RESET_COUNT, 0).coerceAtLeast(0)
    )

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.tag).apply()
        _preferences.value = _preferences.value.copy(language = language)
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        prefs.edit().putString(KEY_UNIT_SYSTEM, unitSystem.name).apply()
        _preferences.value = _preferences.value.copy(unitSystem = unitSystem)
    }

    fun setGuestDisplayName(name: String) {
        val trimmed = name.trim().take(50)
        prefs.edit().putString(KEY_GUEST_DISPLAY_NAME, trimmed).apply()
        _preferences.value = _preferences.value.copy(guestDisplayName = trimmed)
    }

    fun markSignInSuggestionDismissed(timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_PROMPT_DISMISSED, timestampMillis).apply()
        _preferences.value = _preferences.value.copy(lastSignInPromptDismissedAt = timestampMillis)
    }

    fun incrementGuestLogsSaved(): Int {
        val next = _preferences.value.guestLogsSavedCount + 1
        prefs.edit().putInt(KEY_GUEST_LOGS_SAVED, next).apply()
        _preferences.value = _preferences.value.copy(guestLogsSavedCount = next)
        return next
    }

    fun resetGuestLogsSaved() {
        prefs.edit().putInt(KEY_GUEST_LOGS_SAVED, 0).apply()
        _preferences.value = _preferences.value.copy(guestLogsSavedCount = 0)
    }

    fun setLastSyncSuccessMillis(timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_SYNC_SUCCESS, timestampMillis).apply()
        _preferences.value = _preferences.value.copy(lastSyncSuccessMillis = timestampMillis)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
        _preferences.value = _preferences.value.copy(autoBackupEnabled = enabled)
    }

    fun setAutoBackupWifiOnly(wifiOnly: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_WIFI_ONLY, wifiOnly).apply()
        _preferences.value = _preferences.value.copy(autoBackupWifiOnly = wifiOnly)
    }

    fun setUploadPrivatePhotosConsent(consented: Boolean) {
        prefs.edit().putBoolean(KEY_UPLOAD_PRIVATE_PHOTOS_CONSENT, consented).apply()
        _preferences.value = _preferences.value.copy(uploadPrivatePhotosConsent = consented)
    }

    fun setSleepGoalHours(hours: Float) {
        val clamped = hours.coerceIn(5.0f, 11.0f)
        prefs.edit().putFloat(KEY_SLEEP_GOAL_HOURS, clamped).apply()
        _preferences.value = _preferences.value.copy(sleepGoalHours = clamped)
    }

    fun startSleepSession(startMillis: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_ACTIVE_SLEEP_START, startMillis).apply()
        _preferences.value = _preferences.value.copy(activeSleepStartMillis = startMillis)
    }

    fun clearActiveSleepSession() {
        prefs.edit().remove(KEY_ACTIVE_SLEEP_START).apply()
        _preferences.value = _preferences.value.copy(activeSleepStartMillis = 0L)
    }

    fun startNoFapStreak(startMillis: Long = System.currentTimeMillis()) {
        val safeStart = startMillis.coerceAtLeast(1L)
        prefs.edit().putLong(KEY_NOFAP_START_MILLIS, safeStart).apply()
        _preferences.value = _preferences.value.copy(noFapStartMillis = safeStart)
    }

    fun resetNoFapStreak(nowMillis: Long = System.currentTimeMillis()) {
        val currentStart = _preferences.value.noFapStartMillis
        val elapsedDays = if (currentStart > 0L && nowMillis > currentStart) {
            ((nowMillis - currentStart) / 86_400_000L).toInt()
        } else {
            0
        }
        val nextBest = maxOf(_preferences.value.noFapBestDays, elapsedDays)
        val nextResets = _preferences.value.noFapResetCount + 1
        val nextStart = nowMillis.coerceAtLeast(1L)
        prefs.edit()
            .putLong(KEY_NOFAP_START_MILLIS, nextStart)
            .putInt(KEY_NOFAP_BEST_DAYS, nextBest)
            .putInt(KEY_NOFAP_RESET_COUNT, nextResets)
            .apply()
        _preferences.value = _preferences.value.copy(
            noFapStartMillis = nextStart,
            noFapBestDays = nextBest,
            noFapResetCount = nextResets
        )
    }

    fun recordSuccessfulBackup(
        userId: String,
        timestampMillis: Long,
        recordCount: Int,
        deviceLabel: String
    ) {
        prefs.edit()
            .putLong(KEY_LAST_SYNC_SUCCESS, timestampMillis)
            .putLong(backupTimestampKey(userId), timestampMillis)
            .putInt(backupCountKey(userId), recordCount)
            .putString(backupDeviceKey(userId), deviceLabel.take(80))
            .apply()
        _preferences.value = _preferences.value.copy(lastSyncSuccessMillis = timestampMillis)
    }

    fun getLastBackupTimestamp(userId: String): Long =
        prefs.getLong(backupTimestampKey(userId), 0L)

    fun getLastBackupCount(userId: String): Int =
        prefs.getInt(backupCountKey(userId), 0)

    fun getLastBackupDeviceLabel(userId: String): String =
        prefs.getString(backupDeviceKey(userId), "").orEmpty()

    fun recordSuccessfulRestore(userId: String, timestampMillis: Long) {
        prefs.edit().putLong(restoreTimestampKey(userId), timestampMillis).apply()
    }

    fun getLastRestoreTimestamp(userId: String): Long =
        prefs.getLong(restoreTimestampKey(userId), 0L)

    fun clearAccountBackupMetadata(userId: String) {
        prefs.edit()
            .remove(backupTimestampKey(userId))
            .remove(backupCountKey(userId))
            .remove(backupDeviceKey(userId))
            .remove(restoreTimestampKey(userId))
            .apply()
    }

    fun syncFromRemote(themeMode: ThemeMode, language: AppLanguage, unitSystem: UnitSystem) {
        prefs.edit()
            .putString(KEY_THEME_MODE, themeMode.name)
            .putString(KEY_LANGUAGE, language.tag)
            .putString(KEY_UNIT_SYSTEM, unitSystem.name)
            .apply()
        _preferences.value = _preferences.value.copy(
            themeMode = themeMode,
            language = language,
            unitSystem = unitSystem
        )
    }

    private fun backupTimestampKey(userId: String) = "backup_ts_$userId"
    private fun backupCountKey(userId: String) = "backup_count_$userId"
    private fun backupDeviceKey(userId: String) = "backup_device_$userId"
    private fun restoreTimestampKey(userId: String) = "restore_ts_$userId"

    companion object {
        private const val PREFS_NAME = "lifesync_user_preferences"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "language_tag"
        private const val KEY_UNIT_SYSTEM = "unit_system"
        private const val KEY_GUEST_DISPLAY_NAME = "guest_display_name"
        private const val KEY_LAST_PROMPT_DISMISSED = "last_sign_in_prompt_dismissed"
        private const val KEY_GUEST_LOGS_SAVED = "guest_logs_saved_count"
        private const val KEY_LAST_SYNC_SUCCESS = "last_sync_success_millis"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_AUTO_BACKUP_WIFI_ONLY = "auto_backup_wifi_only"
        private const val KEY_UPLOAD_PRIVATE_PHOTOS_CONSENT = "upload_private_photos_consent"
        private const val KEY_SLEEP_GOAL_HOURS = "sleep_goal_hours"
        private const val KEY_ACTIVE_SLEEP_START = "active_sleep_start_millis"
        private const val KEY_NOFAP_START_MILLIS = "nofap_start_millis"
        private const val KEY_NOFAP_BEST_DAYS = "nofap_best_days"
        private const val KEY_NOFAP_RESET_COUNT = "nofap_reset_count"
        const val SIGN_IN_PROMPT_COOLDOWN_MS = 12L * 60L * 60L * 1000L
    }
}
