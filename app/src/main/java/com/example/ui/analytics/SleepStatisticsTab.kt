package com.example.ui.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.analytics.AdvancedSleepStatistics
import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.AnalyticsReportSnapshot
import com.example.data.analytics.DailyMetricPoint
import com.example.data.analytics.SleepNightSummary
import com.example.data.sleep.SleepQuality
import com.example.data.sleep.SleepTrackerEngine
import com.example.ui.components.BiometricCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

fun LazyListScope.sleepStatisticsTabItems(snapshot: AnalyticsReportSnapshot) {
    val adv = snapshot.sleepAdvanced

    if (adv.nights.isEmpty()) {
        item(key = "sleep_empty") {
            SleepEmptyStateCard()
        }
        return
    }

    item(key = "sleep_hero") {
        SleepOverviewHeroCard(adv = adv)
    }

    item(key = "sleep_goal_chart") {
        SleepDurationVsGoalCard(
            points = snapshot.sleepSeries,
            goalHours = adv.goalHours,
            missingDays = adv.missingDaysCount
        )
    }

    item(key = "sleep_timing_range") {
        SleepTimingAndRangeCard(adv = adv)
    }

    item(key = "sleep_quality_rest") {
        SleepQualityBreakdownCard(adv = adv)
    }

    item(key = "sleep_takeaways") {
        SleepTakeawaysCard(adv = adv)
    }

    item(key = "sleep_nights_list") {
        SleepNightsListCard(nights = adv.nights)
    }
}

@Composable
private fun SleepOverviewHeroCard(adv: AdvancedSleepStatistics) {
    val dash = stringResource(R.string.common_no_data_dash)
    val goalLabel = SleepTrackerEngine.formatHoursMinutes(adv.goalHours)
    val avgLabel = adv.averageHours?.let { SleepTrackerEngine.formatHoursMinutes(it) } ?: dash
    val balanceLabel = adv.totalBalanceHours?.let { formatSignedHours(it) } ?: dash
    val balancePositive = (adv.totalBalanceHours ?: 0.0) >= -0.25
    val consistencyLabel = adv.consistencyPercent?.let { "$it%" } ?: dash

    BiometricCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sleep_stats_hero_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.analytics_sleep_hero_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.analytics_sleep_hero_subtitle, goalLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (adv.missingDaysCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = stringResource(R.string.analytics_sleep_missing_days, adv.missingDaysCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 2×2 clean KPI tiles — scannable in one glance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SleepKpiTile(
                    label = stringResource(R.string.analytics_sleep_avg_label),
                    value = avgLabel,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SleepKpiTile(
                    label = stringResource(R.string.analytics_sleep_goal_met),
                    value = if (adv.mainNightsCount > 0) {
                        stringResource(R.string.analytics_sleep_goal_met_value, adv.onTargetNights, adv.mainNightsCount)
                    } else dash,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SleepKpiTile(
                    label = stringResource(R.string.analytics_sleep_balance_label),
                    value = balanceLabel,
                    accent = if (balancePositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                SleepKpiTile(
                    label = stringResource(R.string.analytics_sleep_consistency_label),
                    value = consistencyLabel,
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SleepKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SleepDurationVsGoalCard(
    points: List<DailyMetricPoint>,
    goalHours: Double,
    missingDays: Int
) {
    var selectedIdx by remember(points) {
        mutableStateOf(points.indexOfLast { it.value != null }.takeIf { it >= 0 })
    }
    val selectedPoint = selectedIdx?.let { points.getOrNull(it) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val oliveColor = MaterialTheme.colorScheme.secondary
    val emptySlotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val selectedHighlight = MaterialTheme.colorScheme.primaryContainer

    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.analytics_sleep_chart_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.analytics_sleep_chart_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = stringResource(
                            R.string.analytics_sleep_goal_line_label,
                            SleepTrackerEngine.formatHoursMinutes(goalHours)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            val chartMax = remember(points, goalHours) {
                val maxVal = points.mapNotNull { it.value }.maxOrNull() ?: goalHours
                max(goalHours + 1.5, maxVal + 0.8).coerceAtLeast(6.0)
            }

            val a11yDesc = stringResource(R.string.analytics_sleep_chart_title)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .semantics { contentDescription = a11yDesc }
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty() && size.width > 0) {
                                val slotW = size.width.toFloat() / points.size
                                val idx = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                                selectedIdx = idx
                            }
                        }
                    }
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.62f).coerceIn(6f, 44f)
                val topPad = 14f
                val bottomPad = 12f
                val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Soft baseline
                drawLine(
                    color = emptySlotColor,
                    start = Offset(0f, size.height - bottomPad),
                    end = Offset(size.width, size.height - bottomPad),
                    strokeWidth = 2f
                )

                // Goal dashed line
                val goalY = topPad + usableH * (1f - (goalHours / chartMax).toFloat().coerceIn(0f, 1f))
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )

                // Bars
                points.forEachIndexed { i, pt ->
                    val centerX = slotW * i + slotW / 2f
                    val barLeft = centerX - barW / 2f
                    val isSelected = selectedIdx == i

                    if (isSelected) {
                        drawRoundRect(
                            color = selectedHighlight.copy(alpha = 0.55f),
                            topLeft = Offset(slotW * i + 2f, 0f),
                            size = Size((slotW - 4f).coerceAtLeast(4f), size.height),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }

                    val v = pt.value
                    if (v == null || v <= 0.0) {
                        drawRoundRect(
                            color = emptySlotColor,
                            topLeft = Offset(barLeft, size.height - bottomPad - 8f),
                            size = Size(barW, 8f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    } else {
                        val frac = (v / chartMax).toFloat().coerceIn(0.05f, 1f)
                        val barH = usableH * frac
                        val barTop = size.height - bottomPad - barH
                        val metGoal = v >= (goalHours - 0.5)
                        drawRoundRect(
                            color = if (metGoal) primaryColor else oliveColor.copy(alpha = 0.72f),
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
            }

            // Minimal x-axis labels (first, middle, last for clean readability on any range)
            if (points.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (points.size >= 3) {
                        Text(
                            text = points[points.size / 2].shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = points.last().shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Selected bar detail pill
            if (selectedPoint != null) {
                val valText = selectedPoint.value?.let {
                    SleepTrackerEngine.formatHoursMinutes(it)
                } ?: stringResource(R.string.analytics_no_data_day)
                val deltaText = selectedPoint.value?.let {
                    val d = it - goalHours
                    " (${formatSignedHours(d)})"
                }.orEmpty()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedPoint.fullDateLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$valText$deltaText",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if ((selectedPoint.value ?: 0.0) >= goalHours - 0.5) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (missingDays > 0 && points.size > 1) {
                Text(
                    text = stringResource(R.string.analytics_sleep_takeaway_missing, missingDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SleepTimingAndRangeCard(adv: AdvancedSleepStatistics) {
    val dash = stringResource(R.string.common_no_data_dash)
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.analytics_sleep_timing_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TimingStatTile(
                    icon = Icons.Rounded.DarkMode,
                    label = stringResource(R.string.analytics_sleep_avg_bedtime),
                    value = adv.avgBedTimeMinutes?.let { SleepTrackerEngine.formatDisplayTime(it) } ?: dash,
                    sub = null,
                    modifier = Modifier.weight(1f)
                )
                TimingStatTile(
                    icon = Icons.Rounded.WbSunny,
                    label = stringResource(R.string.analytics_sleep_avg_wake),
                    value = adv.avgWakeTimeMinutes?.let { SleepTrackerEngine.formatDisplayTime(it) } ?: dash,
                    sub = null,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TimingStatTile(
                    icon = null,
                    label = stringResource(R.string.analytics_sleep_shortest),
                    value = adv.shortestNight?.let { SleepTrackerEngine.formatHoursMinutes(it.durationHours) } ?: dash,
                    sub = adv.shortestNight?.dateLabel,
                    modifier = Modifier.weight(1f)
                )
                TimingStatTile(
                    icon = null,
                    label = stringResource(R.string.analytics_sleep_longest),
                    value = adv.longestNight?.let { SleepTrackerEngine.formatHoursMinutes(it.durationHours) } ?: dash,
                    sub = adv.longestNight?.dateLabel,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimingStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (sub != null) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SleepQualityBreakdownCard(adv: AdvancedSleepStatistics) {
    val dash = stringResource(R.string.common_no_data_dash)
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.analytics_sleep_quality_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniRestStat(
                    label = stringResource(R.string.analytics_sleep_avg_quality),
                    value = adv.averageQuality?.let { "${AnalyticsEngine.formatCompact(it, 1)}/5" } ?: dash,
                    modifier = Modifier.weight(1f)
                )
                MiniRestStat(
                    label = stringResource(R.string.analytics_sleep_wakeups_total),
                    value = adv.totalWakeUps.toString(),
                    modifier = Modifier.weight(1f)
                )
                MiniRestStat(
                    label = stringResource(R.string.analytics_sleep_naps_total),
                    value = if (adv.napCount == 0) {
                        "0"
                    } else {
                        stringResource(
                            R.string.analytics_sleep_naps_value,
                            adv.napCount,
                            SleepTrackerEngine.formatHoursMinutes(adv.totalNapHours)
                        )
                    },
                    modifier = Modifier.weight(1.2f)
                )
            }

            if (adv.ratedNightsCount == 0) {
                Text(
                    text = stringResource(R.string.analytics_sleep_quality_no_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Soft botanical proportional bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    adv.qualityDistribution.filter { it.count > 0 }.forEach { bucket ->
                        Box(
                            modifier = Modifier
                                .weight(bucket.count.toFloat())
                                .height(12.dp)
                                .background(qualityBarColor(bucket.quality))
                        )
                    }
                }

                // Compact legend rows
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    adv.qualityDistribution.filter { it.count > 0 }.forEach { bucket ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(qualityBarColor(bucket.quality))
                                )
                                Text(
                                    text = sleepQualityLabel(bucket.quality),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            val pct = ((bucket.count.toDouble() / adv.ratedNightsCount) * 100.0).roundToInt()
                            Text(
                                text = "${bucket.count} ($pct%)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniRestStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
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
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SleepTakeawaysCard(adv: AdvancedSleepStatistics) {
    val lines = mutableListOf<String>()
    val goalStr = SleepTrackerEngine.formatHoursMinutes(adv.goalHours)
    val avgDelta = adv.averageDeltaVsGoalHours
    if (adv.mainNightsCount > 0) {
        when {
            avgDelta != null && avgDelta < -0.5 -> lines.add(
                stringResource(
                    R.string.analytics_sleep_takeaway_goal_short,
                    SleepTrackerEngine.formatHoursMinutes(abs(avgDelta)),
                    goalStr
                )
            )
            avgDelta != null && avgDelta > 0.5 -> lines.add(
                stringResource(
                    R.string.analytics_sleep_takeaway_goal_over,
                    SleepTrackerEngine.formatHoursMinutes(avgDelta),
                    goalStr
                )
            )
            else -> lines.add(
                stringResource(
                    R.string.analytics_sleep_takeaway_goal_met,
                    goalStr,
                    adv.onTargetNights,
                    adv.mainNightsCount
                )
            )
        }
    }
    adv.consistencyPercent?.let { pct ->
        if (pct >= 75) {
            lines.add(stringResource(R.string.analytics_sleep_takeaway_consistent, pct))
        } else {
            lines.add(stringResource(R.string.analytics_sleep_takeaway_irregular, pct))
        }
    }
    if (adv.napCount > 0) {
        lines.add(
            stringResource(
                R.string.analytics_sleep_takeaway_naps,
                adv.napCount,
                SleepTrackerEngine.formatHoursMinutes(adv.totalNapHours)
            )
        )
    }
    if (lines.isEmpty()) return

    BiometricCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = stringResource(R.string.analytics_sleep_takeaways_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            lines.forEach { text ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepNightsListCard(nights: List<SleepNightSummary>) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.analytics_sleep_nights_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            nights.forEachIndexed { idx, night ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
                SleepNightRow(night = night)
            }
        }
    }
}

@Composable
private fun SleepNightRow(night: SleepNightSummary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = night.dateLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (night.isNap) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_nap_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (night.metGoal) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            val metaParts = mutableListOf<String>()
            if (night.bedTimeMinutes != null && night.wakeTimeMinutes != null) {
                metaParts.add(
                    "${SleepTrackerEngine.formatDisplayTime(night.bedTimeMinutes)} → ${SleepTrackerEngine.formatDisplayTime(night.wakeTimeMinutes)}"
                )
            }
            night.quality?.let { metaParts.add(sleepQualityLabel(it)) }
            if (night.wakeUpsCount > 0) {
                metaParts.add(stringResource(R.string.sleep_wakeups_badge, night.wakeUpsCount))
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!night.userNote.isNullOrBlank()) {
                Text(
                    text = night.userNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = SleepTrackerEngine.formatHoursMinutes(night.durationHours),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (night.metGoal || night.isNap) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@Composable
private fun SleepEmptyStateCard() {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(R.string.analytics_sleep_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.analytics_sleep_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun qualityBarColor(quality: SleepQuality): Color = when (quality) {
    SleepQuality.GREAT -> MaterialTheme.colorScheme.primary
    SleepQuality.RESTFUL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    SleepQuality.GOOD -> MaterialTheme.colorScheme.secondary
    SleepQuality.FAIR -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.78f)
    SleepQuality.POOR -> MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
}

@Composable
private fun sleepQualityLabel(quality: SleepQuality): String = when (quality) {
    SleepQuality.POOR -> stringResource(R.string.sleep_quality_poor)
    SleepQuality.FAIR -> stringResource(R.string.sleep_quality_fair)
    SleepQuality.GOOD -> stringResource(R.string.sleep_quality_good)
    SleepQuality.RESTFUL -> stringResource(R.string.sleep_quality_restful)
    SleepQuality.GREAT -> stringResource(R.string.sleep_quality_great)
}

private fun formatSignedHours(hours: Double): String {
    val totalMin = (hours * 60.0).roundToInt()
    if (totalMin == 0) return "0m"
    val sign = if (totalMin > 0) "+" else "−"
    val absMin = abs(totalMin)
    val h = absMin / 60
    val m = absMin % 60
    return when {
        h == 0 -> "$sign${m}m"
        m == 0 -> "$sign${h}h"
        else -> "$sign${h}h ${m}m"
    }
}
