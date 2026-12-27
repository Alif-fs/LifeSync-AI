package com.example.wear.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SensorsOff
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
import androidx.wear.compose.material3.CircularProgressIndicator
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
import com.example.wear.data.local.WearSettingsEntity
import com.example.wear.data.local.WearStepRecordEntity
import com.example.wear.ui.components.WearKeyValueRow
import com.example.wear.ui.components.WearNoticeCard

@Composable
fun StepsScreen(
    capabilities: HealthCapabilitiesState,
    settings: WearSettingsEntity,
    todaySteps: WearStepRecordEntity?,
    history: List<WearStepRecordEntity>,
    onTogglePassiveTracking: () -> Unit,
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
                        text = stringResource(R.string.nav_steps),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!capabilities.hasActivityRecognitionPermission) {
                item {
                    WearNoticeCard(
                        icon = Icons.Rounded.Info,
                        message = stringResource(R.string.steps_permission_needed),
                        actionLabel = stringResource(R.string.action_grant_permission),
                        onActionClick = { permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.transformedHeight(this, spec),
                        actionTestTag = "steps_grant_permission_button"
                    )
                }
            } else if (!capabilities.supportsDailyStepsPassive) {
                item {
                    WearNoticeCard(
                        icon = Icons.Rounded.SensorsOff,
                        message = stringResource(R.string.steps_unsupported),
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.transformedHeight(this, spec)
                    )
                }
            }

            item {
                val count = todaySteps?.steps ?: 0L
                val goal = settings.dailyStepGoal.coerceAtLeast(1L)
                val progress = (count.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                Card(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(64.dp),
                            strokeWidth = 6.dp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = todaySteps?.steps?.toString() ?: stringResource(R.string.no_data_dash),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.steps_daily_goal_fmt, settings.dailyStepGoal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (todaySteps == null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.steps_no_records),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onTogglePassiveTracking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("steps_passive_toggle"),
                    transformation = SurfaceTransformation(spec),
                    colors = if (settings.passiveTrackingEnabled) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text(
                        text = if (settings.passiveTrackingEnabled) {
                            stringResource(R.string.steps_passive_on)
                        } else {
                            stringResource(R.string.steps_passive_off)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (history.isNotEmpty()) {
                item {
                    ListHeader(
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        Text(
                            text = stringResource(R.string.steps_recent),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(history.take(7), key = { it.id }) { record ->
                    Card(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        WearKeyValueRow(
                            label = record.dayKey,
                            value = record.steps.toString(),
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${record.source} · ${record.syncStatus}",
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
