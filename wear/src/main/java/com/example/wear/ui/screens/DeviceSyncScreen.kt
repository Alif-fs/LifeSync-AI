package com.example.wear.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.wear.BuildConfig
import com.example.wear.R
import com.example.wear.data.datalayer.ConnectionState
import com.example.wear.data.datalayer.PhoneConnectionStatus
import com.example.wear.data.health.HealthCapabilitiesState
import com.example.wear.data.local.WearSettingsEntity
import com.example.wear.ui.components.WearKeyValueRow
import com.example.wear.ui.components.formatShortTime

@Composable
fun DeviceSyncScreen(
    settings: WearSettingsEntity,
    capabilities: HealthCapabilitiesState,
    connectionState: ConnectionState,
    pendingCount: Int,
    failedCount: Int,
    lastError: String?,
    onSyncNow: () -> Unit,
    onRetryFailed: () -> Unit,
    onToggleTheme: () -> Unit,
    onRefreshCapabilities: () -> Unit
) {
    val columnState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding
        ) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    Text(
                        text = stringResource(R.string.nav_device_sync),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item {
                Card(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    val statusText = when (connectionState.status) {
                        PhoneConnectionStatus.CONNECTED -> connectionState.phoneNodeName ?: stringResource(R.string.label_connected)
                        PhoneConnectionStatus.CHECKING -> stringResource(R.string.label_checking)
                        PhoneConnectionStatus.DISCONNECTED -> stringResource(R.string.sync_phone_disconnected)
                    }
                    val statusColor = when (connectionState.status) {
                        PhoneConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    WearKeyValueRow(stringResource(R.string.sync_phone_status), statusText, statusColor)
                    WearKeyValueRow(
                        label = stringResource(R.string.label_pending),
                        value = pendingCount.toString(),
                        valueColor = if (pendingCount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                    )
                    WearKeyValueRow(
                        label = stringResource(R.string.label_failed),
                        value = failedCount.toString(),
                        valueColor = if (failedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    val lastSyncStr = settings.lastSyncedAtMillis?.let { formatShortTime(it) }
                        ?: stringResource(R.string.sync_never)
                    Text(
                        text = stringResource(R.string.sync_last_fmt, lastSyncStr),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val note = connectionState.lastSyncMessage ?: lastError
                    if (!note.isNullOrBlank()) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onSyncNow,
                    enabled = !connectionState.isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("sync_now_button"),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.buttonColors(),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text(
                        text = stringResource(
                            if (connectionState.isSyncing) R.string.label_syncing else R.string.action_sync_now
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (failedCount > 0) {
                item {
                    Button(
                        onClick = onRetryFailed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .testTag("sync_retry_failed_button"),
                        transformation = SurfaceTransformation(spec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.sync_retry_failed),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("sync_theme_toggle"),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            imageVector = if (settings.darkThemeEnabled) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text(
                        text = stringResource(
                            if (settings.darkThemeEnabled) R.string.sync_theme_dark else R.string.sync_theme_light
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    Text(
                        text = stringResource(R.string.sync_capabilities),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    onClick = onRefreshCapabilities,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    val yes = stringResource(R.string.label_supported)
                    val no = stringResource(R.string.label_unavailable)
                    WearKeyValueRow(
                        stringResource(R.string.sync_cap_hr),
                        if (capabilities.supportsHeartRateMeasure) yes else no,
                        if (capabilities.supportsHeartRateMeasure) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    WearKeyValueRow(
                        stringResource(R.string.sync_cap_steps),
                        if (capabilities.supportsDailyStepsPassive) yes else no,
                        if (capabilities.supportsDailyStepsPassive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    WearKeyValueRow(
                        stringResource(R.string.sync_cap_passive_hr),
                        if (capabilities.supportsPassiveHeartRate) yes else no,
                        if (capabilities.supportsPassiveHeartRate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    WearKeyValueRow(
                        stringResource(R.string.sync_cap_sleep_state),
                        if (capabilities.supportsUserActivityState) yes else no,
                        if (capabilities.supportsUserActivityState) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    WearKeyValueRow(
                        stringResource(R.string.sync_cap_workouts),
                        capabilities.supportedExercises.size.toString(),
                        if (capabilities.supportedExercises.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    WearKeyValueRow(stringResource(R.string.sync_app_id), "wear")
                    Text(
                        text = BuildConfig.APPLICATION_ID,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
