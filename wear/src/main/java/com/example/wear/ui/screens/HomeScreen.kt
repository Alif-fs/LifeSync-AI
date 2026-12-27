package com.example.wear.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SyncDisabled
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.wear.R
import com.example.wear.data.datalayer.ConnectionState
import com.example.wear.data.datalayer.PhoneConnectionStatus
import com.example.wear.data.local.WearSettingsEntity
import com.example.wear.data.local.WearSleepSummaryEntity
import com.example.wear.data.local.WearStepRecordEntity
import com.example.wear.ui.components.WearNavMetricCard
import com.example.wear.ui.components.formatMinutes

@Composable
fun HomeScreen(
    settings: WearSettingsEntity,
    todaySteps: WearStepRecordEntity?,
    todayHydrationMl: Int,
    latestSleep: WearSleepSummaryEntity?,
    pendingSyncCount: Int,
    connectionState: ConnectionState,
    onOpenSteps: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenHydration: () -> Unit,
    onOpenDeviceSync: () -> Unit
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    contentPadding = ListHeaderDefaults.ContentPadding
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.nav_home),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                val syncLabel = when {
                    pendingSyncCount > 0 -> stringResource(R.string.home_queued_fmt, pendingSyncCount)
                    connectionState.status == PhoneConnectionStatus.CONNECTED -> stringResource(R.string.label_connected)
                    else -> stringResource(R.string.label_offline)
                }
                val syncIcon = if (connectionState.status == PhoneConnectionStatus.CONNECTED) {
                    Icons.Rounded.Sync
                } else {
                    Icons.Rounded.SyncDisabled
                }
                Button(
                    onClick = onOpenDeviceSync,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("home_sync_chip"),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            imageVector = syncIcon,
                            contentDescription = stringResource(R.string.nav_device_sync),
                            modifier = Modifier.size(18.dp),
                            tint = if (connectionState.status == PhoneConnectionStatus.CONNECTED) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                ) {
                    Text(
                        text = syncLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                val stepsVal = todaySteps?.steps?.toString() ?: stringResource(R.string.no_data_dash)
                val stepsSub = if (todaySteps != null) {
                    stringResource(R.string.home_steps_goal_fmt, todaySteps.steps, settings.dailyStepGoal)
                } else {
                    stringResource(R.string.steps_daily_goal_fmt, settings.dailyStepGoal)
                }
                WearNavMetricCard(
                    title = stringResource(R.string.nav_steps),
                    value = stepsVal,
                    subtitle = stepsSub,
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onOpenSteps,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier.transformedHeight(this, spec),
                    testTag = "home_steps_card"
                )
            }

            item {
                WearNavMetricCard(
                    title = stringResource(R.string.nav_activity),
                    value = stringResource(R.string.activity_choose_workout),
                    subtitle = stringResource(R.string.nav_activity),
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenActivity,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier.transformedHeight(this, spec),
                    testTag = "home_activity_card"
                )
            }

            item {
                val sleepVal = latestSleep?.let { formatMinutes(it.durationMinutes) }
                    ?: stringResource(R.string.no_data_dash)
                val sleepSub = latestSleep?.source ?: stringResource(R.string.label_unavailable)
                WearNavMetricCard(
                    title = stringResource(R.string.nav_sleep),
                    value = sleepVal,
                    subtitle = sleepSub,
                    icon = Icons.Rounded.Bedtime,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenSleep,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier.transformedHeight(this, spec),
                    testTag = "home_sleep_card"
                )
            }

            item {
                WearNavMetricCard(
                    title = stringResource(R.string.nav_hydration),
                    value = stringResource(R.string.home_water_fmt, todayHydrationMl),
                    subtitle = stringResource(R.string.hydration_goal_fmt, todayHydrationMl, settings.dailyWaterGoalMl),
                    icon = Icons.Rounded.WaterDrop,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onOpenHydration,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier.transformedHeight(this, spec),
                    testTag = "home_hydration_card"
                )
            }

            item {
                Button(
                    onClick = onOpenDeviceSync,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("home_device_sync_button"),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.nav_device_sync),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
