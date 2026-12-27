package com.example.ui.healthconnect

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.HealthConnectMetricSnapshot
import com.example.data.healthconnect.MetricReadState
import com.example.data.healthconnect.UnifiedHealthRecord
import com.example.ui.components.BiometricCard
import com.example.ui.components.MetricValueText
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestampShort
import com.example.viewmodel.HealthConnectUiState

@Composable
fun HealthConnectScreen(
    uiState: HealthConnectUiState,
    onRequestSinglePermission: (HealthConnectMetric) -> Unit,
    onOpenRevokeSettings: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRevokeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.hc_title),
                subtitle = stringResource(R.string.hc_subtitle),
                trailing = {
                    val (label, color) = when (uiState.availability) {
                        HealthConnectAvailability.AVAILABLE ->
                            stringResource(R.string.hc_status_available) to MaterialTheme.colorScheme.primary
                        HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                            stringResource(R.string.hc_status_update_required) to MaterialTheme.colorScheme.secondary
                        HealthConnectAvailability.UNSUPPORTED_OS ->
                            stringResource(R.string.hc_status_unsupported_os) to MaterialTheme.colorScheme.error
                        HealthConnectAvailability.UNAVAILABLE ->
                            stringResource(R.string.hc_status_unavailable) to MaterialTheme.colorScheme.error
                    }
                    StatusPill(label = label, accentColor = color)
                }
            )
        }

        // Honest disclaimer + Foreground-only background access note
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.hc_disclaimer),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.hc_background_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Availability Action Card when Health Connect isn't ready
        if (uiState.availability != HealthConnectAvailability.AVAILABLE) {
            item {
                BiometricCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val titleText = when (uiState.availability) {
                            HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                                stringResource(R.string.hc_status_update_required)
                            HealthConnectAvailability.UNSUPPORTED_OS ->
                                stringResource(R.string.hc_status_unsupported_os)
                            else -> stringResource(R.string.hc_status_unavailable)
                        }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
                            Button(
                                onClick = onOpenPlayStore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("hc_install_play_store_button")
                            ) {
                                Text(stringResource(R.string.hc_action_install))
                            }
                        }
                    }
                }
            }
        } else {
            // Quick Controls: Refresh + Revoke / Manage
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRefresh,
                        enabled = !uiState.isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hc_refresh_button")
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(stringResource(R.string.hc_action_refresh))
                    }
                    OutlinedButton(
                        onClick = { showRevokeDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hc_manage_revoke_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.hc_action_manage_permissions))
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.hc_permissions_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.hc_permissions_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Individual Permission & Live Reading Cards for all 8 Metrics
        items(HealthConnectMetric.entries, key = { it.name }) { metric ->
            val snapshot = uiState.snapshots[metric] ?: HealthConnectMetricSnapshot(
                metric = metric,
                state = if (uiState.availability == HealthConnectAvailability.AVAILABLE) {
                    MetricReadState.PERMISSION_NEEDED
                } else {
                    MetricReadState.UNAVAILABLE
                }
            )
            val isGranted = uiState.grantedPermissions.contains(metric.permissionName)
            HealthConnectPermissionCard(
                metric = metric,
                snapshot = snapshot,
                isAvailableOnDevice = uiState.availability == HealthConnectAvailability.AVAILABLE,
                isGranted = isGranted,
                onGrantClick = { onRequestSinglePermission(metric) },
                onRevokeClick = { showRevokeDialog = true }
            )
        }

        // Recent Imported Records preview
        if (uiState.importedRecords.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.hc_records_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(uiState.importedRecords.take(20), key = { it.id }) { rec ->
                ImportedRecordCard(record = rec)
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showRevokeDialog) {
        AlertDialog(
            onDismissRequest = { showRevokeDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(stringResource(R.string.hc_revoke_dialog_title)) },
            text = { Text(stringResource(R.string.hc_revoke_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showRevokeDialog = false
                        onOpenRevokeSettings()
                    },
                    modifier = Modifier.testTag("hc_revoke_confirm_open_settings")
                ) {
                    Text(stringResource(R.string.hc_revoke_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun HealthConnectPermissionCard(
    metric: HealthConnectMetric,
    snapshot: HealthConnectMetricSnapshot,
    isAvailableOnDevice: Boolean,
    isGranted: Boolean,
    onGrantClick: () -> Unit,
    onRevokeClick: () -> Unit
) {
    val accent = when (snapshot.state) {
        MetricReadState.AVAILABLE -> MaterialTheme.colorScheme.primary
        MetricReadState.PERMISSION_DENIED, MetricReadState.READ_ERROR -> MaterialTheme.colorScheme.error
        MetricReadState.NO_RECORDS -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    BiometricCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hc_card_${metric.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = metric.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(metric.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val statusText = when (snapshot.state) {
                        MetricReadState.AVAILABLE -> stringResource(R.string.hc_action_granted)
                        MetricReadState.PERMISSION_NEEDED -> stringResource(R.string.hc_state_permission_needed)
                        MetricReadState.PERMISSION_DENIED -> stringResource(R.string.hc_state_denied)
                        MetricReadState.NO_RECORDS -> stringResource(R.string.hc_state_no_records)
                        MetricReadState.UNAVAILABLE -> stringResource(R.string.hc_state_unavailable)
                        MetricReadState.READ_ERROR -> stringResource(R.string.hc_state_read_error)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                if (isAvailableOnDevice) {
                    if (isGranted) {
                        OutlinedButton(
                            onClick = onRevokeClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hc_revoke_${metric.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.hc_action_revoke))
                        }
                    } else {
                        Button(
                            onClick = onGrantClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hc_grant_${metric.name.lowercase()}")
                        ) {
                            Text(stringResource(R.string.hc_action_grant))
                        }
                    }
                }
            }

            // Always explain why this individual permission is requested
            Text(
                text = stringResource(metric.reasonRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Display real reading, source device, and measurement timestamp when available
            if (snapshot.state == MetricReadState.AVAILABLE && snapshot.latestValueFormatted != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    MetricValueText(
                        value = snapshot.latestValueFormatted,
                        unit = snapshot.unit,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        snapshot.sourceDevice?.let { dev ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Smartphone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hc_source_device_label, dev),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = formatTimestampShort(snapshot.timestampMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportedRecordCard(record: UnifiedHealthRecord) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = stringResource(R.string.hc_badge_imported),
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.hc_source_device_label, record.sourceDevice),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatTimestampShort(record.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${record.valueFormatted} ${record.unit}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun HealthConnectMetric.icon(): ImageVector = when (this) {
    HealthConnectMetric.STEPS -> Icons.Rounded.DirectionsWalk
    HealthConnectMetric.SLEEP_SESSIONS -> Icons.Rounded.Bedtime
    HealthConnectMetric.EXERCISE_SESSIONS -> Icons.Rounded.DirectionsRun
    HealthConnectMetric.DISTANCE -> Icons.Rounded.Route
    HealthConnectMetric.ACTIVE_ENERGY -> Icons.Rounded.LocalFireDepartment
}
