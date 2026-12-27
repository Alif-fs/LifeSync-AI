package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.AccountDeletionResult
import com.example.data.backup.BackupDashboardSnapshot
import com.example.data.backup.BackupExecutionResult
import com.example.data.backup.BackupRecoveryManager
import com.example.data.backup.BackupStatusLevel
import com.example.data.backup.RestoreExecutionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BackupFeedbackBanner {
    data class BackupCompleted(val result: BackupExecutionResult) : BackupFeedbackBanner
    data class RestoreCompleted(val result: RestoreExecutionResult) : BackupFeedbackBanner
    data class ExportCompleted(val formatLabel: String, val recordCount: Int) : BackupFeedbackBanner
    data class ImportCompleted(val result: RestoreExecutionResult) : BackupFeedbackBanner
    data class Error(val message: String) : BackupFeedbackBanner
}

data class BackupDashboardUiState(
    val snapshot: BackupDashboardSnapshot = BackupDashboardSnapshot(),
    val isBackupRunning: Boolean = false,
    val isRestoreRunning: Boolean = false,
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val feedback: BackupFeedbackBanner? = null,
    val lastDeletionResult: AccountDeletionResult? = null
)

class BackupRecoveryViewModel(
    private val userId: String,
    private val isGuest: Boolean,
    private val manager: BackupRecoveryManager,
    private val setPhotoConsent: (Boolean) -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupDashboardUiState())
    val uiState: StateFlow<BackupDashboardUiState> = _uiState.asStateFlow()

    fun refresh(isOnline: Boolean) {
        viewModelScope.launch {
            val snapshot = manager.loadSnapshot(userId, isGuest, isOnline)
            _uiState.value = _uiState.value.copy(snapshot = snapshot)
        }
    }

    fun runManualBackup(isOnline: Boolean, retryFailedFirst: Boolean = true) {
        if (_uiState.value.isBackupRunning || _uiState.value.isRestoreRunning) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isBackupRunning = true,
                feedback = null,
                snapshot = _uiState.value.snapshot.copy(statusLevel = BackupStatusLevel.BACKUP_RUNNING)
            )
            val result = manager.runManualBackup(expectedUid = userId, retryFailedFirst = retryFailedFirst)
            val refreshed = manager.loadSnapshot(userId, isGuest, isOnline)
            _uiState.value = _uiState.value.copy(
                snapshot = refreshed,
                isBackupRunning = false,
                feedback = result.fold(
                    onSuccess = { BackupFeedbackBanner.BackupCompleted(it) },
                    onFailure = { BackupFeedbackBanner.Error(it.localizedMessage ?: "Backup failed.") }
                )
            )
        }
    }

    fun restoreFromCloud(isOnline: Boolean) {
        if (_uiState.value.isBackupRunning || _uiState.value.isRestoreRunning) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRestoreRunning = true,
                feedback = null,
                snapshot = _uiState.value.snapshot.copy(statusLevel = BackupStatusLevel.RESTORE_RUNNING)
            )
            val result = manager.restoreFromCloud(expectedUid = userId)
            val refreshed = manager.loadSnapshot(userId, isGuest, isOnline)
            _uiState.value = _uiState.value.copy(
                snapshot = refreshed,
                isRestoreRunning = false,
                feedback = result.fold(
                    onSuccess = { BackupFeedbackBanner.RestoreCompleted(it) },
                    onFailure = { BackupFeedbackBanner.Error(it.localizedMessage ?: "Restore failed.") }
                )
            )
        }
    }

    fun toggleAutoBackup(enabled: Boolean, isOnline: Boolean) {
        val wifiOnly = _uiState.value.snapshot.autoBackupWifiOnly
        manager.applyAutoBackupPreference(userId, isGuest, enabled, wifiOnly)
        refresh(isOnline)
    }

    fun toggleWifiOnly(wifiOnly: Boolean, isOnline: Boolean) {
        val enabled = _uiState.value.snapshot.autoBackupEnabled
        manager.applyAutoBackupPreference(userId, isGuest, enabled, wifiOnly)
        refresh(isOnline)
    }

    fun togglePrivatePhotosConsent(consented: Boolean, isOnline: Boolean) {
        setPhotoConsent(consented)
        refresh(isOnline)
    }

    fun exportPersonalData(context: Context, uri: Uri, asCsv: Boolean) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, feedback = null)
            val ownerUid = if (isGuest) "local_guest" else userId
            val result = manager.exportPersonalDataToUri(context, uri, ownerUid, asCsv)
            _uiState.value = _uiState.value.copy(
                isExporting = false,
                feedback = result.fold(
                    onSuccess = { count ->
                        BackupFeedbackBanner.ExportCompleted(if (asCsv) "CSV" else "JSON", count)
                    },
                    onFailure = {
                        BackupFeedbackBanner.Error(it.localizedMessage ?: "Export failed.")
                    }
                )
            )
        }
    }

    fun importBackupFile(context: Context, uri: Uri, isOnline: Boolean) {
        if (_uiState.value.isImporting) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isImporting = true, feedback = null)
            val targetUid = if (isGuest) "local_guest" else userId
            val result = manager.importPersonalDataFromUri(context, uri, targetUid, isGuest)
            val refreshed = manager.loadSnapshot(userId, isGuest, isOnline)
            _uiState.value = _uiState.value.copy(
                snapshot = refreshed,
                isImporting = false,
                feedback = result.fold(
                    onSuccess = { BackupFeedbackBanner.ImportCompleted(it) },
                    onFailure = { BackupFeedbackBanner.Error(it.localizedMessage ?: "Import failed.") }
                )
            )
        }
    }

    fun deleteAccountAndData(
        isOnline: Boolean,
        onComplete: (AccountDeletionResult) -> Unit
    ) {
        if (_uiState.value.isDeletingAccount) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDeletingAccount = true, feedback = null)
            val outcome = manager.deleteAccountAndData(expectedUid = userId, isGuest = isGuest)
            val refreshed = manager.loadSnapshot(userId, isGuest, isOnline)
            _uiState.value = _uiState.value.copy(
                snapshot = refreshed,
                isDeletingAccount = false,
                lastDeletionResult = outcome,
                feedback = if (!outcome.errorMessage.isNullOrBlank()) {
                    BackupFeedbackBanner.Error(outcome.errorMessage)
                } else null
            )
            onComplete(outcome)
        }
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedback = null)
    }

    fun clearDeletionResult() {
        _uiState.value = _uiState.value.copy(lastDeletionResult = null)
    }
}
