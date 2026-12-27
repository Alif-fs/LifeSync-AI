package com.example.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.repository.SyncStatusSummary
import com.example.data.wearsync.DeviceLinkStatus
import com.example.data.wearsync.TwoWaySyncStatus
import com.example.ui.components.BiometricCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestampShort

@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    isGuest: Boolean,
    isSigningIn: Boolean,
    isSyncing: Boolean,
    authErrorMessage: String?,
    localPendingCount: Int,
    themeMode: ThemeMode,
    language: AppLanguage,
    unitSystem: UnitSystem,
    cachedRecordCount: Int,
    onSignInClick: () -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onSignOut: () -> Unit,
    isOnline: Boolean = true,
    isBackgroundSyncRunning: Boolean = false,
    syncSummary: SyncStatusSummary = SyncStatusSummary(),
    lastSyncSuccessMillis: Long = 0L,
    onSyncNow: () -> Unit = {},
    lastBackupSuccessMillis: Long = 0L,
    onOpenBackupRecovery: () -> Unit = {},
    healthConnectGrantedCount: Int = 0,
    healthConnectTotalCount: Int = 8,
    healthConnectAvailable: Boolean = false,
    onOpenHealthConnect: () -> Unit = {},
    watchSyncStatus: TwoWaySyncStatus = TwoWaySyncStatus(),
    onSyncWatchNow: () -> Unit = {},
    isAdminAuthorized: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val resolvedName = displayName.ifBlank {
        stringResource(R.string.guest_default_name)
    }

    val initials = resolvedName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "LS" }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.profile_title),
                subtitle = stringResource(R.string.profile_subtitle)
            )
        }

        // Account Card
        item {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isGuest) {
                            Text(
                                text = stringResource(R.string.guest_profile_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusPill(
                                label = stringResource(R.string.guest_mode_badge),
                                accentColor = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            if (email.isNotBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = if (isSyncing) {
                                    stringResource(R.string.guest_sync_in_progress)
                                } else {
                                    stringResource(R.string.profile_signed_in_badge)
                                },
                                accentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = { showEditNameDialog = true },
                        modifier = Modifier.testTag("profile_edit_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.profile_edit_name),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Cloud Backup & Sign-In Card when signed out (Guest Mode)
        if (isGuest) {
            item {
                BiometricCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.guest_sync_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (localPendingCount > 0) {
                                    Text(
                                        text = stringResource(R.string.guest_sync_pending_count, localPendingCount),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.guest_sync_card_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!authErrorMessage.isNullOrBlank()) {
                            ErrorBanner(message = authErrorMessage)
                        }

                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("profile_google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(stringResource(R.string.auth_signing_in))
                            } else {
                                Text(stringResource(R.string.auth_sign_in_google))
                            }
                        }
                    }
                }
            }
        }

        // Appearance / Theme
        item {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_appearance_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                            label = { Text(stringResource(R.string.profile_theme_system)) },
                            modifier = Modifier.testTag("theme_chip_system")
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                            label = { Text(stringResource(R.string.profile_theme_light)) },
                            modifier = Modifier.testTag("theme_chip_light")
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeChange(ThemeMode.DARK) },
                            label = { Text(stringResource(R.string.profile_theme_dark)) },
                            modifier = Modifier.testTag("theme_chip_dark")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = stringResource(R.string.profile_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text(stringResource(R.string.profile_language_en)) },
                            modifier = Modifier.testTag("lang_chip_en")
                        )
                        FilterChip(
                            selected = language == AppLanguage.BENGALI,
                            onClick = { onLanguageChange(AppLanguage.BENGALI) },
                            label = { Text(stringResource(R.string.profile_language_bn)) },
                            modifier = Modifier.testTag("lang_chip_bn")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = stringResource(R.string.profile_units_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = unitSystem == UnitSystem.METRIC,
                            onClick = { onUnitSystemChange(UnitSystem.METRIC) },
                            label = { Text(stringResource(R.string.profile_units_metric)) },
                            modifier = Modifier.testTag("unit_chip_metric")
                        )
                        FilterChip(
                            selected = unitSystem == UnitSystem.IMPERIAL,
                            onClick = { onUnitSystemChange(UnitSystem.IMPERIAL) },
                            label = { Text(stringResource(R.string.profile_units_imperial)) },
                            modifier = Modifier.testTag("unit_chip_imperial")
                        )
                    }
                }
            }
        }

        // Backup & Recovery Dashboard Entry
        item {
            val backupBadge = when {
                isGuest -> stringResource(R.string.backup_status_local_only)
                !isOnline -> stringResource(R.string.backup_status_offline)
                syncSummary.failedCount > 0 -> stringResource(R.string.backup_status_attention)
                syncSummary.pendingCount > 0 -> stringResource(R.string.backup_status_pending)
                else -> stringResource(R.string.backup_status_protected)
            }
            val backupAccent = when {
                isGuest -> MaterialTheme.colorScheme.secondary
                !isOnline || syncSummary.failedCount > 0 -> MaterialTheme.colorScheme.error
                syncSummary.pendingCount > 0 -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.primary
            }
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_backup_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(backupAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backup,
                                    contentDescription = null,
                                    tint = backupAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.backup_profile_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(label = backupBadge, accentColor = backupAccent)
                    }
                    Text(
                        text = stringResource(R.string.backup_profile_card_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (lastBackupSuccessMillis > 0L) {
                            stringResource(R.string.backup_last_timestamp, formatTimestampShort(lastBackupSuccessMillis))
                        } else {
                            stringResource(R.string.backup_never_backed_up)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = onOpenBackupRecovery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.backup_open_dashboard))
                    }
                }
            }
        }

        // Offline-First Sync Center
        item {
            val statusLabel = when {
                !isOnline -> stringResource(R.string.sync_status_offline)
                isBackgroundSyncRunning -> stringResource(R.string.sync_status_syncing)
                syncSummary.failedCount > 0 -> stringResource(R.string.sync_status_failed, syncSummary.failedCount)
                syncSummary.pendingCount > 0 -> stringResource(R.string.sync_status_pending, syncSummary.pendingCount)
                else -> stringResource(R.string.sync_status_online)
            }
            val statusAccent = when {
                !isOnline || syncSummary.failedCount > 0 -> MaterialTheme.colorScheme.error
                isBackgroundSyncRunning || syncSummary.pendingCount > 0 -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.primary
            }
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_sync_center_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(statusAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Rounded.Sync else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = statusAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.sync_status_center_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(label = statusLabel, accentColor = statusAccent)
                    }

                    Text(
                        text = stringResource(R.string.sync_status_center_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SyncCounterItem(
                            label = stringResource(R.string.sync_metric_pending),
                            value = syncSummary.pendingCount.toString(),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        SyncCounterItem(
                            label = stringResource(R.string.sync_metric_failed),
                            value = syncSummary.failedCount.toString(),
                            color = if (syncSummary.failedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        SyncCounterItem(
                            label = stringResource(R.string.sync_metric_last_sync),
                            value = if (lastSyncSuccessMillis > 0L) {
                                formatTimestampShort(lastSyncSuccessMillis)
                            } else {
                                stringResource(R.string.sync_never)
                            },
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    syncSummary.device?.let { dev ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.sync_device_label)}: ${dev.manufacturer} ${dev.model} · ${dev.osVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!syncSummary.lastError.isNullOrBlank()) {
                        ErrorBanner(
                            message = stringResource(R.string.sync_queued_error_hint, syncSummary.lastError)
                        )
                    }

                    if (!isGuest) {
                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = !isBackgroundSyncRunning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_sync_now_button")
                        ) {
                            if (isBackgroundSyncRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.sync_status_syncing))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (syncSummary.failedCount > 0) {
                                        stringResource(R.string.sync_action_retry_failed)
                                    } else {
                                        stringResource(R.string.sync_action_sync_now)
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val watchBadge = when (watchSyncStatus.watchConnection.status) {
                        DeviceLinkStatus.CONNECTED -> stringResource(R.string.watch_sync_connected)
                        DeviceLinkStatus.BLUETOOTH_UNAVAILABLE -> stringResource(R.string.watch_sync_bt_off)
                        DeviceLinkStatus.DATA_LAYER_UNAVAILABLE -> stringResource(R.string.watch_sync_datalayer_missing)
                        DeviceLinkStatus.CHECKING -> stringResource(R.string.watch_sync_checking)
                        DeviceLinkStatus.DISCONNECTED -> stringResource(R.string.watch_sync_disconnected)
                    }
                    val watchBadgeColor = when (watchSyncStatus.watchConnection.status) {
                        DeviceLinkStatus.CONNECTED -> MaterialTheme.colorScheme.primary
                        DeviceLinkStatus.BLUETOOTH_UNAVAILABLE,
                        DeviceLinkStatus.DATA_LAYER_UNAVAILABLE -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.secondary
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.watch_sync_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(label = watchBadge, accentColor = watchBadgeColor)
                        }
                        Text(
                            text = stringResource(
                                R.string.watch_sync_counts,
                                watchSyncStatus.pendingToWatchCount,
                                watchSyncStatus.receivedFromWatchCount,
                                watchSyncStatus.duplicatesBlockedCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        watchSyncStatus.lastWatchAckAtMillis?.let { ackMillis ->
                            Text(
                                text = stringResource(R.string.watch_sync_last_ack, formatTimestampShort(ackMillis)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = watchSyncStatus.lastMessage ?: stringResource(R.string.watch_sync_pairing_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onSyncWatchNow,
                            enabled = !watchSyncStatus.isSyncingNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_sync_watch_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.watch_sync_action))
                        }
                    }
                }
            }
        }

        // Admin Panel Entry Card
        item {
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_admin_panel_card"),
                containerColor = if (isAdminAuthorized) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                }
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_profile_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.admin_profile_card_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (isAdminAuthorized) {
                                stringResource(R.string.admin_badge_verified)
                            } else {
                                stringResource(R.string.admin_badge_restricted)
                            },
                            accentColor = if (isAdminAuthorized) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAdminPanel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_admin_panel_button")
                    ) {
                        Text(stringResource(R.string.admin_open_button))
                    }
                }
            }
        }

        // Foundation Infrastructure Status
        item {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_infrastructure_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    InfrastructureRow(
                        icon = Icons.Rounded.Storage,
                        title = stringResource(R.string.profile_room_status_label),
                        description = stringResource(R.string.sync_room_v2_desc, cachedRecordCount, syncSummary.pendingCount),
                        badge = stringResource(R.string.home_status_ready),
                        accent = MaterialTheme.colorScheme.primary
                    )
                    InfrastructureRow(
                        icon = if (isGuest) Icons.Rounded.CloudUpload else Icons.Rounded.CloudDone,
                        title = stringResource(R.string.profile_firebase_status_label),
                        description = if (isGuest) {
                            stringResource(R.string.guest_firebase_signed_out_desc)
                        } else {
                            stringResource(R.string.guest_signed_in_cloud_ready)
                        },
                        badge = if (isGuest) {
                            stringResource(R.string.home_status_local_only)
                        } else {
                            stringResource(R.string.home_status_connected)
                        },
                        accent = if (isGuest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    InfrastructureRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.profile_ai_status_label),
                        description = stringResource(R.string.profile_ai_status_desc),
                        badge = stringResource(R.string.home_status_connected),
                        accent = MaterialTheme.colorScheme.secondary
                    )
                    InfrastructureRow(
                        icon = Icons.Rounded.HealthAndSafety,
                        title = stringResource(R.string.hc_profile_status_label),
                        description = if (healthConnectAvailable) {
                            stringResource(R.string.hc_profile_status_desc, healthConnectGrantedCount, healthConnectTotalCount)
                        } else {
                            stringResource(R.string.hc_status_unavailable)
                        },
                        badge = if (healthConnectAvailable) {
                            stringResource(R.string.hc_status_available)
                        } else {
                            stringResource(R.string.hc_state_unavailable)
                        },
                        accent = if (healthConnectAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenHealthConnect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_health_connect_button")
                    ) {
                        Text(stringResource(R.string.hc_open_hub))
                    }
                    InfrastructureRow(
                        icon = Icons.Rounded.Watch,
                        title = stringResource(R.string.profile_wear_status_label),
                        description = stringResource(R.string.profile_wear_status_desc),
                        badge = stringResource(R.string.home_status_planned),
                        accent = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Sign Out (only shown when signed in)
        if (!isGuest) {
            item {
                OutlinedButton(
                    onClick = { showSignOutConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.profile_sign_out))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(displayName) }
        var err by remember { mutableStateOf<String?>(null) }
        val errMsg = stringResource(R.string.profile_error_name_length)

        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text(stringResource(R.string.profile_edit_name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it.take(50)
                            err = null
                        },
                        label = { Text(stringResource(R.string.profile_display_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(
                            text = err.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.length !in 1..50) {
                        err = errMsg
                        return@Button
                    }
                    onUpdateDisplayName(trimmed)
                    showEditNameDialog = false
                }) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text(stringResource(R.string.profile_sign_out_confirm_title)) },
            text = { Text(stringResource(R.string.profile_sign_out_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("profile_confirm_sign_out_button")
                ) {
                    Text(stringResource(R.string.profile_sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun InfrastructureRow(
    icon: ImageVector,
    title: String,
    description: String,
    badge: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatusPill(label = badge, accentColor = accent)
    }
}

@Composable
private fun SyncCounterItem(
    label: String,
    value: String,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}
