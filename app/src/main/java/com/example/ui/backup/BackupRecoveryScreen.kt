package com.example.ui.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.backup.BackupStatusLevel
import com.example.ui.components.BiometricCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.BackupDashboardUiState
import com.example.viewmodel.BackupFeedbackBanner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupRecoveryScreen(
    uiState: BackupDashboardUiState,
    isSigningIn: Boolean,
    onSignInClick: () -> Unit,
    onBackUpNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onRetryFailed: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onTogglePrivatePhotosConsent: (Boolean) -> Unit,
    onExportPersonalData: (Uri, Boolean) -> Unit,
    onImportBackupFile: (Uri) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.snapshot
    var showDeleteStepOne by remember { mutableStateOf(false) }
    var showDeleteStepTwo by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }

    val dateSuffix = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportPersonalData(uri, false)
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportPersonalData(uri, true)
    }
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackupFile(uri)
    }

    val (statusLabel, statusColor, statusIcon) = when (snapshot.statusLevel) {
        BackupStatusLevel.PROTECTED -> Triple(
            stringResource(R.string.backup_status_protected),
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CloudDone
        )
        BackupStatusLevel.PENDING -> Triple(
            stringResource(R.string.backup_status_pending),
            MaterialTheme.colorScheme.secondary,
            Icons.Rounded.CloudUpload
        )
        BackupStatusLevel.ATTENTION_NEEDED -> Triple(
            stringResource(R.string.backup_status_attention),
            MaterialTheme.colorScheme.error,
            Icons.Rounded.SyncProblem
        )
        BackupStatusLevel.OFFLINE -> Triple(
            stringResource(R.string.backup_status_offline),
            MaterialTheme.colorScheme.secondary,
            Icons.Rounded.CloudOff
        )
        BackupStatusLevel.BACKUP_RUNNING -> Triple(
            stringResource(R.string.backup_status_backing_up),
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CloudUpload
        )
        BackupStatusLevel.RESTORE_RUNNING -> Triple(
            stringResource(R.string.backup_status_restoring),
            MaterialTheme.colorScheme.tertiary,
            Icons.Rounded.CloudDownload
        )
        BackupStatusLevel.LOCAL_ONLY -> Triple(
            stringResource(R.string.backup_status_local_only),
            MaterialTheme.colorScheme.secondary,
            Icons.Rounded.Lock
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            SectionHeader(
                title = stringResource(R.string.backup_title),
                subtitle = stringResource(R.string.backup_subtitle)
            )
        }

        // Status Feedback Banner
        item(key = "feedback") {
            AnimatedVisibility(visible = uiState.feedback != null) {
                uiState.feedback?.let { fb ->
                    when (fb) {
                        is BackupFeedbackBanner.BackupCompleted -> {
                            val r = fb.result
                            val msg = if (r.isFullySuccessful) {
                                stringResource(
                                    R.string.backup_feedback_success,
                                    r.uploadedCount,
                                    r.skippedDuplicates,
                                    r.privatePhotosSkipped
                                )
                            } else {
                                stringResource(
                                    R.string.backup_feedback_partial,
                                    r.uploadedCount,
                                    r.failedCount
                                )
                            }
                            FeedbackBanner(
                                message = msg,
                                isError = !r.isFullySuccessful,
                                onDismiss = onDismissFeedback
                            )
                        }
                        is BackupFeedbackBanner.RestoreCompleted -> {
                            val r = fb.result
                            FeedbackBanner(
                                message = stringResource(
                                    R.string.backup_feedback_restored,
                                    r.totalRestored,
                                    r.duplicatesSkipped,
                                    r.preservedLocalUnsynced
                                ),
                                isError = false,
                                onDismiss = onDismissFeedback
                            )
                        }
                        is BackupFeedbackBanner.ExportCompleted -> {
                            FeedbackBanner(
                                message = stringResource(
                                    R.string.backup_feedback_exported,
                                    fb.formatLabel,
                                    fb.recordCount
                                ),
                                isError = false,
                                onDismiss = onDismissFeedback
                            )
                        }
                        is BackupFeedbackBanner.ImportCompleted -> {
                            val r = fb.result
                            FeedbackBanner(
                                message = stringResource(
                                    R.string.backup_feedback_imported,
                                    r.totalRestored,
                                    r.duplicatesSkipped
                                ),
                                isError = false,
                                onDismiss = onDismissFeedback
                            )
                        }
                        is BackupFeedbackBanner.Error -> {
                            FeedbackBanner(
                                message = fb.message,
                                isError = true,
                                onDismiss = onDismissFeedback
                            )
                        }
                    }
                }
            }
        }

        // Botanical Hero Status Card
        item(key = "hero_status") {
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_status_hero_card"),
                borderColor = statusColor.copy(alpha = 0.24f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f),
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = statusLabel,
                                    tint = statusColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.backup_dashboard_heading),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (snapshot.lastBackupSuccessMillis > 0L) {
                                        stringResource(
                                            R.string.backup_last_timestamp,
                                            formatTimestampShort(snapshot.lastBackupSuccessMillis)
                                        )
                                    } else {
                                        stringResource(R.string.backup_never_backed_up)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(label = statusLabel, accentColor = statusColor)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackupMetricCell(
                            label = stringResource(R.string.backup_metric_local),
                            value = snapshot.localTotalRecords.toString(),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        BackupMetricCell(
                            label = stringResource(R.string.backup_metric_synced),
                            value = snapshot.syncedRecords.toString(),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        BackupMetricCell(
                            label = stringResource(R.string.backup_metric_pending),
                            value = snapshot.pendingCount.toString(),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        BackupMetricCell(
                            label = stringResource(R.string.backup_metric_failed),
                            value = snapshot.failedCount.toString(),
                            color = if (snapshot.failedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (snapshot.lastRestoreSuccessMillis > 0L) {
                        Text(
                            text = stringResource(
                                R.string.backup_last_restore,
                                formatTimestampShort(snapshot.lastRestoreSuccessMillis)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (snapshot.lastBackupDeviceLabel.isNotBlank()) {
                        Text(
                            text = stringResource(
                                R.string.backup_last_device,
                                snapshot.lastBackupDeviceLabel,
                                snapshot.lastBackupRecordCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Actions Card (Sign-in prompt when guest, or Backup / Restore / Retry when signed in)
        item(key = "actions_card") {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionRowTitle(
                        icon = Icons.Rounded.Backup,
                        title = stringResource(R.string.backup_actions_title),
                        subtitle = stringResource(R.string.backup_safety_guarantee)
                    )

                    if (snapshot.isGuest) {
                        Text(
                            text = stringResource(R.string.backup_guest_explanation),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.auth_sign_in_google))
                        }
                    } else {
                        if (!snapshot.lastErrorMessage.isNullOrBlank()) {
                            ErrorBanner(
                                message = stringResource(
                                    R.string.sync_queued_error_hint,
                                    snapshot.lastErrorMessage
                                )
                            )
                        }

                        Button(
                            onClick = onBackUpNow,
                            enabled = !uiState.isBackupRunning && !uiState.isRestoreRunning && snapshot.isOnline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_now_button")
                        ) {
                            if (uiState.isBackupRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_status_backing_up))
                            } else {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_action_now))
                            }
                        }

                        OutlinedButton(
                            onClick = onRestoreFromCloud,
                            enabled = !uiState.isBackupRunning && !uiState.isRestoreRunning && snapshot.isOnline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_restore_button")
                        ) {
                            if (uiState.isRestoreRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_status_restoring))
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_action_restore))
                            }
                        }

                        if (snapshot.failedCount > 0) {
                            OutlinedButton(
                                onClick = onRetryFailed,
                                enabled = !uiState.isBackupRunning && snapshot.isOnline,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("backup_retry_failed_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.backup_action_retry_failed, snapshot.failedCount))
                            }
                        }
                    }
                }
            }
        }

        // Settings & Privacy Card
        item(key = "settings_privacy") {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionRowTitle(
                        icon = Icons.Rounded.Shield,
                        title = stringResource(R.string.backup_privacy_title),
                        subtitle = stringResource(R.string.backup_privacy_subtitle)
                    )

                    ToggleRow(
                        title = stringResource(R.string.backup_auto_title),
                        subtitle = stringResource(R.string.backup_auto_desc),
                        checked = snapshot.autoBackupEnabled,
                        onCheckedChange = onToggleAutoBackup,
                        testTag = "backup_auto_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    ToggleRow(
                        title = stringResource(R.string.backup_wifi_only_title),
                        subtitle = stringResource(R.string.backup_wifi_only_desc),
                        checked = snapshot.autoBackupWifiOnly,
                        enabled = snapshot.autoBackupEnabled,
                        onCheckedChange = onToggleWifiOnly,
                        testTag = "backup_wifi_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    ToggleRow(
                        title = stringResource(R.string.backup_photos_consent_title),
                        subtitle = stringResource(
                            R.string.backup_photos_consent_desc,
                            snapshot.localPrivatePhotosCount
                        ),
                        checked = snapshot.uploadPrivatePhotosConsent,
                        onCheckedChange = onTogglePrivatePhotosConsent,
                        testTag = "backup_photo_consent_switch"
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.38f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = stringResource(R.string.backup_photos_never_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Device Migration & Personal Data Export/Import
        item(key = "migration_export") {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionRowTitle(
                        icon = Icons.Rounded.PhoneAndroid,
                        title = stringResource(R.string.backup_migration_title),
                        subtitle = stringResource(R.string.backup_current_device, snapshot.currentDeviceLabel)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MigrationStepRow(number = "1", text = stringResource(R.string.backup_migration_step_1))
                        MigrationStepRow(number = "2", text = stringResource(R.string.backup_migration_step_2))
                        MigrationStepRow(number = "3", text = stringResource(R.string.backup_migration_step_3))
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Text(
                        text = stringResource(R.string.backup_export_heading),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.backup_export_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { exportJsonLauncher.launch("lifesync_backup_$dateSuffix.json") },
                            enabled = !uiState.isExporting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_export_json_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.backup_export_json))
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("lifesync_data_$dateSuffix.csv") },
                            enabled = !uiState.isExporting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_export_csv_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.backup_export_csv))
                        }
                    }

                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                        enabled = !uiState.isImporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_import_json_button")
                    ) {
                        if (uiState.isImporting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.backup_import_json))
                    }
                }
            }
        }

        // Danger Zone: Account / Local Data Deletion
        item(key = "danger_zone") {
            BiometricCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionRowTitle(
                        icon = Icons.Rounded.DeleteForever,
                        title = if (snapshot.isGuest) {
                            stringResource(R.string.backup_delete_guest_title)
                        } else {
                            stringResource(R.string.backup_delete_account_title)
                        },
                        subtitle = if (snapshot.isGuest) {
                            stringResource(R.string.backup_delete_guest_desc)
                        } else {
                            stringResource(R.string.backup_delete_account_desc)
                        },
                        iconTint = MaterialTheme.colorScheme.error
                    )

                    OutlinedButton(
                        onClick = { showDeleteStepOne = true },
                        enabled = !uiState.isDeletingAccount,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_delete_account_button")
                    ) {
                        if (uiState.isDeletingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.error,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            if (snapshot.isGuest) {
                                stringResource(R.string.backup_delete_guest_action)
                            } else {
                                stringResource(R.string.backup_delete_account_action)
                            }
                        )
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Deletion Step 1: Warn & offer export first
    if (showDeleteStepOne) {
        AlertDialog(
            onDismissRequest = { showDeleteStepOne = false },
            title = {
                Text(
                    if (snapshot.isGuest) stringResource(R.string.backup_delete_guest_title)
                    else stringResource(R.string.backup_delete_account_title)
                )
            },
            text = {
                Text(stringResource(R.string.backup_delete_step1_body))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteStepOne = false
                        deleteConfirmText = ""
                        showDeleteStepTwo = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("backup_delete_continue_button")
                ) {
                    Text(stringResource(R.string.backup_delete_continue))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showDeleteStepOne = false
                            exportJsonLauncher.launch("lifesync_backup_$dateSuffix.json")
                        }
                    ) {
                        Text(stringResource(R.string.backup_export_first))
                    }
                    TextButton(onClick = { showDeleteStepOne = false }) {
                        Text(stringResource(R.string.common_cancel))
                    }
                }
            }
        )
    }

    // Deletion Step 2: Explicit typed DELETE confirmation
    if (showDeleteStepTwo) {
        val isMatch = deleteConfirmText.trim().equals("DELETE", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { showDeleteStepTwo = false },
            title = { Text(stringResource(R.string.backup_delete_step2_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.backup_delete_step2_body),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it.take(12) },
                        label = { Text(stringResource(R.string.backup_delete_type_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_delete_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteStepTwo = false
                        onConfirmDeleteAccount()
                    },
                    enabled = isMatch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("backup_delete_final_confirm_button")
                ) {
                    Text(stringResource(R.string.backup_delete_final_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteStepTwo = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun BackupMetricCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                RoundedCornerShape(12.dp)
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionRowTitle(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun MigrationStepRow(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FeedbackBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val bg = if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    val fg = if (isError) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_feedback_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.SyncProblem else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = fg,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close), color = fg)
            }
        }
    }
}
