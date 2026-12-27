package com.example.wear.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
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
import com.example.wear.R
import com.example.wear.data.health.HealthCapabilitiesState
import com.example.wear.data.local.WearHeartRateEntity
import com.example.wear.ui.components.WearKeyValueRow
import com.example.wear.ui.components.WearNoticeCard
import com.example.wear.ui.components.formatShortTime
import com.example.wear.viewmodel.HeartRateMeasureUiState

@Composable
fun HeartRateScreen(
    capabilities: HealthCapabilitiesState,
    measureState: HeartRateMeasureUiState,
    latestReading: WearHeartRateEntity?,
    recentReadings: List<WearHeartRateEntity>,
    onStartMeasure: () -> Unit,
    onStopMeasure: () -> Unit,
    onPermissionResult: () -> Unit
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onPermissionResult() }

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
                        text = stringResource(R.string.nav_heart_rate),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (!capabilities.hasBodySensorsPermission) {
                item {
                    WearNoticeCard(
                        icon = Icons.Rounded.Info,
                        message = stringResource(R.string.hr_permission_needed),
                        actionLabel = stringResource(R.string.action_grant_permission),
                        onActionClick = { permissionLauncher.launch(Manifest.permission.BODY_SENSORS) },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.transformedHeight(this, spec),
                        actionTestTag = "hr_grant_permission_button"
                    )
                }
            } else if (!capabilities.supportsHeartRateMeasure) {
                item {
                    WearNoticeCard(
                        icon = Icons.Rounded.SensorsOff,
                        message = stringResource(R.string.hr_unsupported),
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.transformedHeight(this, spec)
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val displayBpm = measureState.liveBpm ?: latestReading?.bpm
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = stringResource(R.string.nav_heart_rate),
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = displayBpm?.toString() ?: stringResource(R.string.no_data_dash),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = measureState.statusText
                                ?: latestReading?.let { "${it.accuracy} · ${formatShortTime(it.recordedAtMillis)}" }
                                ?: stringResource(R.string.hr_no_reading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (capabilities.hasBodySensorsPermission && capabilities.supportsHeartRateMeasure) {
                item {
                    Button(
                        onClick = { if (measureState.isMeasuring) onStopMeasure() else onStartMeasure() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .testTag("hr_measure_button"),
                        transformation = SurfaceTransformation(spec),
                        colors = if (measureState.isMeasuring) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = if (measureState.isMeasuring) Icons.Rounded.Stop else Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    ) {
                        Text(
                            text = stringResource(
                                if (measureState.isMeasuring) R.string.hr_stop_measuring else R.string.hr_measure_now
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (recentReadings.isNotEmpty()) {
                item {
                    ListHeader(
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        Text(
                            text = stringResource(R.string.hr_recent_readings),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(recentReadings.take(6), key = { it.id }) { reading ->
                    Card(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        WearKeyValueRow(
                            label = formatShortTime(reading.recordedAtMillis),
                            value = stringResource(R.string.home_bpm_fmt, reading.bpm),
                            valueColor = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "${reading.source} · ${reading.syncStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
