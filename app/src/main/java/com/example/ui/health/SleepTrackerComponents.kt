package com.example.ui.health

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.analytics.AnalyticsEngine
import com.example.data.sleep.ParsedSleepEntry
import com.example.data.sleep.SleepEntryDetails
import com.example.data.sleep.SleepInsightsSnapshot
import com.example.data.sleep.SleepQuality
import com.example.data.sleep.SleepTrackerEngine
import com.example.ui.components.BiometricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncStateBadge
import com.example.ui.components.formatTimestampShort
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun SleepTrackerHeroCard(
    insights: SleepInsightsSnapshot,
    activeSleepStartMillis: Long,
    onStartSleepTimer: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onWakeAndLog: (startMillis: Long, endMillis: Long) -> Unit,
    onOpenManualLog: () -> Unit,
    onChangeGoal: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var showGoalDialog by remember { mutableStateOf(false) }
    var nowMillis by remember(activeSleepStartMillis) { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(activeSleepStartMillis) {
        while (activeSleepStartMillis > 0L) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val isTimerActive = activeSleepStartMillis > 0L
    val elapsedHours = if (isTimerActive) {
        ((nowMillis - activeSleepStartMillis).coerceAtLeast(0L)) / 3_600_000.0
    } else 0.0

    BiometricCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sleep_tracker_hero_card"),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f),
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isTimerActive) Icons.Rounded.NightsStay else Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTimerActive) {
                            stringResource(R.string.sleep_timer_running)
                        } else {
                            stringResource(R.string.sleep_tracker_title)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isTimerActive) {
                            stringResource(
                                R.string.sleep_timer_started_at,
                                SleepTrackerEngine.formatDisplayTime(
                                    SleepTrackerEngine.minutesOfDayFromMillis(activeSleepStartMillis)
                                )
                            )
                        } else {
                            stringResource(R.string.sleep_tracker_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { showGoalDialog = true }
                        .testTag("sleep_goal_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.sleep_goal_chip,
                                SleepTrackerEngine.formatHoursMinutes(insights.goalHours)
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (isTimerActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = SleepTrackerEngine.formatHoursMinutes(elapsedHours),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("sleep_live_elapsed_text")
                        )
                        StatusPill(
                            label = stringResource(R.string.sleep_timer_running),
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onWakeAndLog(activeSleepStartMillis, System.currentTimeMillis()) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sleep_wake_and_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.sleep_wake_and_log),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onCancelSleepTimer,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sleep_cancel_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.sleep_cancel_timer))
                    }
                }
            } else {
                // Show latest night summary if available
                val latest = insights.latestEntry
                if (latest != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.health_latest_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = SleepTrackerEngine.formatHoursMinutes(latest.durationHours),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val bed = latest.details.bedTimeMinutes
                                val wake = latest.details.wakeTimeMinutes
                                if (bed != null && wake != null) {
                                    Text(
                                        text = "${SleepTrackerEngine.formatDisplayTime(bed)} → ${SleepTrackerEngine.formatDisplayTime(wake)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    Text(
                                        text = formatTimestampShort(latest.recordedAtMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                latest.details.quality?.let { q ->
                                    StatusPill(
                                        label = stringResource(q.labelRes()),
                                        accentColor = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStartSleepTimer,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sleep_start_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.sleep_start_button),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenManualLog,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sleep_open_log_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.sleep_log_button),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        SleepGoalDialog(
            currentGoalHours = insights.goalHours.toFloat(),
            onDismiss = { showGoalDialog = false },
            onSave = { updated ->
                onChangeGoal(updated)
                showGoalDialog = false
            }
        )
    }
}

@Composable
fun SleepInsightsCard(
    insights: SleepInsightsSnapshot,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val missedGoalBarColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
    val emptySlotColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val goalLineColor = MaterialTheme.colorScheme.tertiary

    BiometricCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sleep_insights_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sleep_insights_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.sleep_chart_goal_line,
                        SleepTrackerEngine.formatHoursMinutes(insights.goalHours)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            // 7-day rounded bar chart with goal line (uses DrawScope dimensions)
            val maxHours = maxOf(
                insights.goalHours + 1.5,
                insights.last7Days.mapNotNull { it.hours }.maxOrNull() ?: 0.0,
                9.5
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                ) {
                    val bars = insights.last7Days
                    if (bars.isEmpty()) return@Canvas

                    val slotWidth = size.width / bars.size
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                    val topPad = 8.dp.toPx()
                    val usableHeight = (size.height - topPad).coerceAtLeast(1f)

                    // Goal dashed reference line
                    val goalRatio = (insights.goalHours / maxHours).toFloat().coerceIn(0f, 1f)
                    val goalY = topPad + usableHeight * (1f - goalRatio)
                    drawLine(
                        color = goalLineColor.copy(alpha = 0.7f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    bars.forEachIndexed { index, bar ->
                        val centerX = slotWidth * index + slotWidth / 2f
                        val left = centerX - barWidth / 2f
                        // Background empty track
                        drawRoundRect(
                            color = emptySlotColor.copy(alpha = 0.65f),
                            topLeft = Offset(left, topPad),
                            size = Size(barWidth, usableHeight),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        val hours = bar.hours
                        if (hours != null && hours > 0.0) {
                            val ratio = (hours / maxHours).toFloat().coerceIn(0.05f, 1f)
                            val h = usableHeight * ratio
                            drawRoundRect(
                                color = if (bar.metGoal) barColor else missedGoalBarColor,
                                topLeft = Offset(left, size.height - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    insights.last7Days.forEach { bar ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = bar.hours?.let {
                                    String.format(Locale.US, "%.1f", it)
                                } ?: stringResource(R.string.common_no_data_dash),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bar.hours != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                            Text(
                                text = bar.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (bar.isToday) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            if (insights.nightsLogged7d == 0) {
                Text(
                    text = stringResource(R.string.sleep_no_logs_7d),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Key stat row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SleepStatTile(
                    label = stringResource(R.string.sleep_metric_avg),
                    value = insights.averageHours7d?.let { SleepTrackerEngine.formatHoursMinutes(it) }
                        ?: stringResource(R.string.common_no_data_dash),
                    modifier = Modifier.weight(1f)
                )
                SleepStatTile(
                    label = stringResource(R.string.sleep_metric_on_target),
                    value = if (insights.nightsLogged7d > 0) {
                        stringResource(
                            R.string.sleep_on_target_value,
                            insights.onTargetNights7d,
                            insights.nightsLogged7d
                        )
                    } else stringResource(R.string.common_no_data_dash),
                    modifier = Modifier.weight(1f)
                )
                SleepStatTile(
                    label = stringResource(R.string.sleep_metric_balance),
                    value = insights.balanceHours7d?.let { bal ->
                        val sign = if (bal >= 0.0) "+" else "-"
                        "$sign${SleepTrackerEngine.formatHoursMinutes(abs(bal))}"
                    } ?: stringResource(R.string.common_no_data_dash),
                    modifier = Modifier.weight(1f)
                )
            }
            if (insights.consistencyPercent != null || insights.averageQuality7d != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (insights.consistencyPercent != null) {
                        SleepStatTile(
                            label = stringResource(R.string.sleep_metric_consistency),
                            value = "${insights.consistencyPercent}%",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (insights.averageQuality7d != null) {
                        SleepStatTile(
                            label = stringResource(R.string.sleep_metric_quality),
                            value = String.format(Locale.US, "%.1f/5", insights.averageQuality7d),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SleepSessionHistoryRow(
    entry: ParsedSleepEntry,
    syncStatus: String?,
    onDelete: () -> Unit
) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SleepTrackerEngine.formatHoursMinutes(entry.durationHours),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (entry.details.isNap) {
                        StatusPill(
                            label = stringResource(R.string.sleep_nap_badge),
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    entry.details.quality?.let { q ->
                        StatusPill(
                            label = stringResource(q.labelRes()),
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                val bed = entry.details.bedTimeMinutes
                val wake = entry.details.wakeTimeMinutes
                if (bed != null && wake != null) {
                    Text(
                        text = "${SleepTrackerEngine.formatDisplayTime(bed)} → ${SleepTrackerEngine.formatDisplayTime(wake)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimestampShort(entry.recordedAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.details.wakeUpsCount > 0) {
                        Text(
                            text = stringResource(R.string.sleep_wakeups_badge, entry.details.wakeUpsCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SyncStateBadge(
                        status = syncStatus,
                        pendingLabel = stringResource(R.string.sync_badge_pending),
                        failedLabel = stringResource(R.string.sync_badge_failed),
                        syncedLabel = stringResource(R.string.sync_badge_synced)
                    )
                }
                if (!entry.details.userNote.isNullOrBlank()) {
                    Text(
                        text = entry.details.userNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("health_delete_${entry.dto.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.health_cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AdvancedSleepLogDialog(
    initialBedMinutes: Int = 23 * 60,
    initialWakeMinutes: Int = 7 * 60,
    initialIsToday: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (durationHours: Double, encodedNote: String?, recordedAtMillis: Long) -> Unit
) {
    val context = LocalContext.current
    var bedMinutes by remember { mutableIntStateOf(initialBedMinutes) }
    var wakeMinutes by remember { mutableIntStateOf(initialWakeMinutes) }
    var selectedQuality by remember { mutableStateOf<SleepQuality?>(SleepQuality.GOOD) }
    var wakeUps by remember { mutableIntStateOf(0) }
    var isNap by remember { mutableStateOf(false) }
    var isToday by remember { mutableStateOf(initialIsToday) }
    var noteText by remember { mutableStateOf("") }
    var showMoreOptions by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val durationHours = SleepTrackerEngine.computeDurationHours(bedMinutes, wakeMinutes)
    val durationErrorText = stringResource(R.string.sleep_error_duration)

    val bedPresets = listOf(22 * 60 + 30, 23 * 60, 23 * 60 + 30, 0)
    val wakePresets = listOf(6 * 60, 6 * 60 + 30, 7 * 60, 7 * 60 + 30)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_log_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live calculated duration banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_duration_calculated),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = SleepTrackerEngine.formatHoursMinutes(durationHours),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("sleep_dialog_calculated_duration")
                        )
                    }
                }

                // Today / Yesterday toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sleep_log_date_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isToday,
                        onClick = { isToday = true },
                        label = { Text(stringResource(R.string.sleep_date_today)) }
                    )
                    FilterChip(
                        selected = !isToday,
                        onClick = { isToday = false },
                        label = { Text(stringResource(R.string.sleep_date_yesterday)) }
                    )
                }

                // Bedtime & Wake time picker tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimePickerTile(
                        label = stringResource(R.string.sleep_bedtime_label),
                        timeText = SleepTrackerEngine.formatDisplayTime(bedMinutes),
                        icon = Icons.Rounded.NightsStay,
                        testTag = "sleep_pick_bedtime",
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    bedMinutes = h * 60 + m
                                    validationError = null
                                },
                                bedMinutes / 60,
                                bedMinutes % 60,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimePickerTile(
                        label = stringResource(R.string.sleep_waketime_label),
                        timeText = SleepTrackerEngine.formatDisplayTime(wakeMinutes),
                        icon = Icons.Rounded.WbSunny,
                        testTag = "sleep_pick_waketime",
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    wakeMinutes = h * 60 + m
                                    validationError = null
                                },
                                wakeMinutes / 60,
                                wakeMinutes % 60,
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick bedtime presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bedPresets.forEach { preset ->
                        FilterChip(
                            selected = bedMinutes == preset,
                            onClick = {
                                bedMinutes = preset
                                validationError = null
                            },
                            label = { Text(SleepTrackerEngine.formatDisplayTime(preset)) }
                        )
                    }
                }

                // Quick wake presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wakePresets.forEach { preset ->
                        FilterChip(
                            selected = wakeMinutes == preset,
                            onClick = {
                                wakeMinutes = preset
                                validationError = null
                            },
                            label = { Text(SleepTrackerEngine.formatDisplayTime(preset)) }
                        )
                    }
                }

                // Sleep Quality pills
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.sleep_quality_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SleepQuality.entries.forEach { quality ->
                            FilterChip(
                                selected = selectedQuality == quality,
                                onClick = {
                                    selectedQuality = if (selectedQuality == quality) null else quality
                                },
                                label = { Text(stringResource(quality.labelRes())) }
                            )
                        }
                    }
                }

                // Collapsible extra fields so normal logging stays super fast
                TextButton(
                    onClick = { showMoreOptions = !showMoreOptions },
                    modifier = Modifier.testTag("sleep_toggle_more_options")
                ) {
                    Text(
                        text = stringResource(
                            if (showMoreOptions) R.string.sleep_hide_options else R.string.sleep_more_options
                        )
                    )
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showMoreOptions) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Wake-ups stepper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_wakeups_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (wakeUps > 0) wakeUps-- },
                                    modifier = Modifier.testTag("sleep_wakeups_minus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.sleep_cd_decrease_wakeups)
                                    )
                                }
                                Text(
                                    text = wakeUps.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = { if (wakeUps < 10) wakeUps++ },
                                    modifier = Modifier.testTag("sleep_wakeups_plus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.sleep_cd_increase_wakeups)
                                    )
                                }
                            }
                        }

                        // Nap toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_nap_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = isNap,
                                onCheckedChange = { isNap = it },
                                modifier = Modifier.testTag("sleep_nap_switch")
                            )
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it.take(120) },
                            label = {
                                Text("${stringResource(R.string.common_note)} (${stringResource(R.string.common_optional)})")
                            },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (durationHours < 0.25 || durationHours > 20.0) {
                        validationError = durationErrorText
                        return@Button
                    }
                    val baseDay = if (isToday) {
                        AnalyticsEngine.startOfDayMillis(System.currentTimeMillis())
                    } else {
                        AnalyticsEngine.addDays(
                            AnalyticsEngine.startOfDayMillis(System.currentTimeMillis()),
                            -1
                        )
                    }
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = baseDay
                        set(Calendar.HOUR_OF_DAY, wakeMinutes / 60)
                        set(Calendar.MINUTE, wakeMinutes % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val encoded = SleepTrackerEngine.encodeNote(
                        SleepEntryDetails(
                            bedTimeMinutes = bedMinutes,
                            wakeTimeMinutes = wakeMinutes,
                            quality = selectedQuality,
                            wakeUpsCount = wakeUps,
                            isNap = isNap,
                            userNote = noteText.ifBlank { null }
                        )
                    )
                    onSave(durationHours, encoded, cal.timeInMillis)
                },
                modifier = Modifier.testTag("sleep_dialog_save_button")
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

@Composable
private fun TimePickerTile(
    label: String,
    timeText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.sleep_pick_time_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SleepGoalDialog(
    currentGoalHours: Float,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit
) {
    var goal by remember { mutableStateOf(currentGoalHours.coerceIn(5.0f, 11.0f)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_goal_dialog_title)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.sleep_goal_dialog_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(
                        onClick = { goal = (goal - 0.5f).coerceAtLeast(5.0f) },
                        modifier = Modifier.testTag("sleep_goal_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.sleep_cd_decrease_goal)
                        )
                    }
                    Text(
                        text = SleepTrackerEngine.formatHoursMinutes(goal.toDouble()),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { goal = (goal + 0.5f).coerceAtMost(11.0f) },
                        modifier = Modifier.testTag("sleep_goal_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.sleep_cd_increase_goal)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(goal) },
                modifier = Modifier.testTag("sleep_goal_save_button")
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

private fun SleepQuality.labelRes(): Int = when (this) {
    SleepQuality.POOR -> R.string.sleep_quality_poor
    SleepQuality.FAIR -> R.string.sleep_quality_fair
    SleepQuality.GOOD -> R.string.sleep_quality_good
    SleepQuality.RESTFUL -> R.string.sleep_quality_restful
    SleepQuality.GREAT -> R.string.sleep_quality_great
}
