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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.example.wear.data.health.ActiveExerciseState
import com.example.wear.data.health.HealthCapabilitiesState
import com.example.wear.data.health.SupportedExerciseOption
import com.example.wear.data.local.WearExerciseSessionEntity
import com.example.wear.ui.components.WearKeyValueRow
import com.example.wear.ui.components.WearNoticeCard
import com.example.wear.ui.components.formatDuration
import com.example.wear.ui.components.formatShortDate
import kotlin.math.roundToInt

@Composable
fun ActivityScreen(
    capabilities: HealthCapabilitiesState,
    activeExercise: ActiveExerciseState,
    timerSeconds: Long,
    workoutMessage: String?,
    recentSessions: List<WearExerciseSessionEntity>,
    onStartWorkout: (SupportedExerciseOption) -> Unit,
    onPauseWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onEndWorkout: () -> Unit,
    onPermissionResult: () -> Unit
) {
    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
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
                        text = stringResource(R.string.nav_activity),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (activeExercise.isActive) {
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
                            Text(
                                text = activeExercise.exerciseName.ifBlank { stringResource(R.string.nav_activity) },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = formatDuration(maxOf(activeExercise.activeDurationSeconds, timerSeconds)),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    if (activeExercise.isPaused) R.string.activity_paused_label
                                    else R.string.activity_active_label
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            activeExercise.currentHeartRateBpm?.let { bpm ->
                                WearKeyValueRow("HR", "$bpm bpm", MaterialTheme.colorScheme.tertiary)
                            }
                            activeExercise.totalCalories?.let { kcal ->
                                WearKeyValueRow("Energy", "${kcal.roundToInt()} kcal")
                            }
                            activeExercise.totalDistanceMeters?.let { meters ->
                                WearKeyValueRow("Distance", String.format("%.2f km", meters / 1000.0))
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { if (activeExercise.isPaused) onResumeWorkout() else onPauseWorkout() },
                            modifier = Modifier.weight(1f).testTag("activity_pause_resume_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            icon = {
                                Icon(
                                    imageVector = if (activeExercise.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = stringResource(
                                        if (activeExercise.isPaused) R.string.action_resume else R.string.action_pause
                                    ),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(
                                text = stringResource(
                                    if (activeExercise.isPaused) R.string.action_resume else R.string.action_pause
                                ),
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onEndWorkout,
                            modifier = Modifier.weight(1f).testTag("activity_end_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = stringResource(R.string.action_end),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(text = stringResource(R.string.action_end), maxLines = 1)
                        }
                    }
                }
            } else {
                if (!capabilities.hasActivityRecognitionPermission || !capabilities.hasBodySensorsPermission) {
                    item {
                        WearNoticeCard(
                            icon = Icons.Rounded.Info,
                            message = stringResource(R.string.activity_permission_needed),
                            actionLabel = stringResource(R.string.action_grant_permission),
                            onActionClick = {
                                permissionsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACTIVITY_RECOGNITION,
                                        Manifest.permission.BODY_SENSORS
                                    )
                                )
                            },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier.transformedHeight(this, spec),
                            actionTestTag = "activity_grant_permission_button"
                        )
                    }
                }

                if (workoutMessage != null) {
                    item {
                        WearNoticeCard(
                            icon = Icons.Rounded.Info,
                            message = workoutMessage,
                            tint = MaterialTheme.colorScheme.primary,
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier.transformedHeight(this, spec)
                        )
                    }
                }

                if (!capabilities.healthServicesAvailable) {
                    item {
                        WearNoticeCard(
                            icon = Icons.Rounded.SensorsOff,
                            message = stringResource(R.string.activity_hs_unavailable),
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier.transformedHeight(this, spec)
                        )
                    }
                } else if (capabilities.supportedExercises.isEmpty()) {
                    item {
                        WearNoticeCard(
                            icon = Icons.Rounded.SensorsOff,
                            message = stringResource(R.string.activity_no_supported_types),
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier.transformedHeight(this, spec)
                        )
                    }
                } else {
                    items(capabilities.supportedExercises, key = { it.displayName }) { option ->
                        val capsSummary = buildList {
                            if (option.supportsHeartRate) add("HR")
                            if (option.supportsCalories) add("kcal")
                            if (option.supportsDistance) add("dist")
                        }.joinToString(" · ").ifEmpty { stringResource(R.string.label_supported) }
                        Button(
                            onClick = { onStartWorkout(option) },
                            enabled = capabilities.hasActivityRecognitionPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec)
                                .testTag("activity_start_${option.displayName.lowercase()}"),
                            transformation = SurfaceTransformation(spec),
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                                    contentDescription = option.displayName,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            },
                            secondaryLabel = {
                                Text(text = capsSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        ) {
                            Text(text = option.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    Text(
                        text = stringResource(R.string.activity_history),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (recentSessions.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.activity_none_recorded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                items(recentSessions.take(5), key = { it.id }) { session ->
                    Card(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        WearKeyValueRow(
                            label = "${session.exerciseTypeName} · ${formatShortDate(session.startMillis)}",
                            value = formatDuration(session.durationSeconds),
                            valueColor = MaterialTheme.colorScheme.tertiary
                        )
                        val detail = buildList {
                            session.avgHeartRateBpm?.let { add("${it} bpm avg") }
                            session.activeCalories?.let { add("${it.roundToInt()} kcal") }
                            add(session.syncStatus)
                        }.joinToString(" · ")
                        Text(
                            text = detail,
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
