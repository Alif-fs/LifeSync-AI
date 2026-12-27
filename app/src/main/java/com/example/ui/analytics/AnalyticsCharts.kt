package com.example.ui.analytics

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.DailyMetricPoint
import com.example.data.analytics.HabitDaySummary
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs

@Composable
fun InteractiveTrendLineChart(
    points: List<DailyMetricPoint>,
    unitLabel: String,
    accentColor: Color,
    showMinMaxBand: Boolean,
    chartDescription: String,
    missingLabel: String,
    modifier: Modifier = Modifier,
    decimals: Int = 1
) {
    var selectedIndex by remember(points) {
        mutableStateOf(points.indexOfLast { it.value != null }.takeIf { it >= 0 })
    }

    val validValues = points.flatMap { pt ->
        listOfNotNull(pt.value, if (showMinMaxBand) pt.minValue else null, if (showMinMaxBand) pt.maxValue else null)
    }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val missingSlotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (validValues.isEmpty()) {
            EmptyChartState(message = missingLabel)
            return
        }

        val rawMin = validValues.minOrNull() ?: 0.0
        val rawMax = validValues.maxOrNull() ?: 1.0
        val pad = ((rawMax - rawMin) * 0.18).coerceAtLeast(if (rawMax > 10.0) 4.0 else 0.5)
        val yMin = (rawMin - pad).coerceAtLeast(0.0)
        val yMax = rawMax + pad
        val ySpan = (yMax - yMin).coerceAtLeast(1.0)

        // Selected day tooltip
        val activePoint = selectedIndex?.let { points.getOrNull(it) }
        AnimatedVisibility(visible = activePoint != null) {
            activePoint?.let { pt ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pt.fullDateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (pt.value != null) {
                                    stringResource(R.string.analytics_records_count, pt.recordCount)
                                } else {
                                    missingLabel
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pt.value != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${AnalyticsEngine.formatCompact(pt.value, decimals)} $unitLabel",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = accentColor
                                )
                                if (showMinMaxBand && pt.minValue != null && pt.maxValue != null && pt.maxValue != pt.minValue) {
                                    Text(
                                        text = "${AnalyticsEngine.formatCompact(pt.minValue, 0)}–${AnalyticsEngine.formatCompact(pt.maxValue, 0)} $unitLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(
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

        // Responsive Canvas with tap-to-inspect
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .semantics { contentDescription = chartDescription }
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty() && size.width > 0) {
                                val stepX = if (points.size > 1) size.width.toFloat() / (points.size - 1) else size.width.toFloat()
                                val closest = if (points.size == 1) 0 else {
                                    points.indices.minByOrNull { idx ->
                                        abs(offset.x - idx * stepX)
                                    }
                                }
                                selectedIndex = closest
                            }
                        }
                    }
            ) {
                val topPad = 14.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val leftPad = 8.dp.toPx()
                val rightPad = 8.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Horizontal reference grid lines
                repeat(4) { i ->
                    val y = topPad + chartH * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                }

                fun xFor(index: Int): Float =
                    if (points.size <= 1) leftPad + chartW / 2f
                    else leftPad + (index.toFloat() / (points.size - 1)) * chartW

                fun yFor(value: Double): Float =
                    topPad + chartH - (((value - yMin) / ySpan).toFloat().coerceIn(0f, 1f) * chartH)

                // Honest missing-day vertical tick indicators at baseline
                points.forEachIndexed { idx, pt ->
                    if (pt.value == null) {
                        val x = xFor(idx)
                        drawLine(
                            color = missingSlotColor,
                            start = Offset(x, topPad + chartH - 8.dp.toPx()),
                            end = Offset(x, topPad + chartH),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Min-Max band vertical stems for Heart Rate
                if (showMinMaxBand) {
                    points.forEachIndexed { idx, pt ->
                        if (pt.minValue != null && pt.maxValue != null && pt.maxValue > pt.minValue) {
                            val x = xFor(idx)
                            drawLine(
                                color = accentColor.copy(alpha = 0.35f),
                                start = Offset(x, yFor(pt.maxValue)),
                                end = Offset(x, yFor(pt.minValue)),
                                strokeWidth = 5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Build segmented paths ONLY across consecutive non-null days (never bridge missing gaps falsely!)
                var currentSegment = mutableListOf<Offset>()
                val segments = mutableListOf<List<Offset>>()
                points.forEachIndexed { idx, pt ->
                    if (pt.value != null) {
                        currentSegment.add(Offset(xFor(idx), yFor(pt.value)))
                    } else if (currentSegment.isNotEmpty()) {
                        segments.add(currentSegment)
                        currentSegment = mutableListOf()
                    }
                }
                if (currentSegment.isNotEmpty()) segments.add(currentSegment)

                segments.forEach { seg ->
                    if (seg.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(seg.first().x, seg.first().y)
                            for (i in 1 until seg.size) {
                                lineTo(seg[i].x, seg[i].y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(seg.last().x, topPad + chartH)
                            lineTo(seg.first().x, topPad + chartH)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                                startY = topPad,
                                endY = topPad + chartH
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(
                                width = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Draw points & highlight selected
                points.forEachIndexed { idx, pt ->
                    if (pt.value != null) {
                        val center = Offset(xFor(idx), yFor(pt.value))
                        val isSelected = idx == selectedIndex
                        if (isSelected) {
                            drawLine(
                                color = accentColor.copy(alpha = 0.35f),
                                start = Offset(center.x, topPad),
                                end = Offset(center.x, topPad + chartH),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = 0.24f),
                                radius = 10.dp.toPx(),
                                center = center
                            )
                        }
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = accentColor,
                            radius = if (isSelected) 3.8.dp.toPx() else 2.6.dp.toPx(),
                            center = center
                        )
                    }
                }
            }
        }

        // X-axis range labels (start, mid, end) + min/max reference
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.firstOrNull()?.shortLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${AnalyticsEngine.formatCompact(rawMin, decimals)}–${AnalyticsEngine.formatCompact(rawMax, decimals)} $unitLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = points.lastOrNull()?.shortLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InteractiveBarTrendChart(
    points: List<DailyMetricPoint>,
    unitLabel: String,
    barColor: Color,
    chartDescription: String,
    missingLabel: String,
    modifier: Modifier = Modifier,
    decimals: Int = 0
) {
    var selectedIndex by remember(points) {
        mutableStateOf(points.indexOfLast { it.value != null }.takeIf { it >= 0 })
    }
    val validValues = points.mapNotNull { it.value }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val missingBarColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (validValues.isEmpty()) {
            EmptyChartState(message = missingLabel)
            return
        }

        val maxValue = (validValues.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
        val activePoint = selectedIndex?.let { points.getOrNull(it) }

        AnimatedVisibility(visible = activePoint != null) {
            activePoint?.let { pt ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = barColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, barColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pt.fullDateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (pt.value != null) {
                                    stringResource(R.string.analytics_records_count, pt.recordCount)
                                } else {
                                    missingLabel
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pt.value != null) {
                            Text(
                                text = "${AnalyticsEngine.formatCompact(pt.value, decimals)} $unitLabel",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = barColor
                            )
                        }
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .semantics { contentDescription = chartDescription }
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val slotWidth = size.width.toFloat() / points.size
                            val idx = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
                }
        ) {
            val topPad = 10.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val slotW = size.width / points.size.coerceAtLeast(1)
            val barW = (slotW * 0.58f).coerceIn(4.dp.toPx(), 28.dp.toPx())

            repeat(3) { i ->
                val y = topPad + chartH * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
                )
            }

            points.forEachIndexed { idx, pt ->
                val left = idx * slotW + (slotW - barW) / 2f
                val isSelected = idx == selectedIndex
                if (pt.value == null || pt.value <= 0.0) {
                    // Honest missing-day dashed stub
                    drawRoundRect(
                        color = if (isSelected) barColor.copy(alpha = 0.35f) else missingBarColor,
                        topLeft = Offset(left, topPad + chartH - 4.dp.toPx()),
                        size = Size(barW, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                } else {
                    val ratio = (pt.value / maxValue).toFloat().coerceIn(0.05f, 1f)
                    val barH = chartH * ratio
                    val top = topPad + chartH - barH
                    drawRoundRect(
                        color = if (isSelected) barColor else barColor.copy(alpha = 0.72f),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 3f, barW / 3f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.firstOrNull()?.shortLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stringResource(R.string.analytics_peak_label)}: ${AnalyticsEngine.formatCompact(maxValue, decimals)} $unitLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = points.lastOrNull()?.shortLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HabitCalendarGrid(
    monthTitle: String,
    days: List<HabitDaySummary>,
    selectedDayMillis: Long?,
    onSelectDay: (HabitDaySummary) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weekdayLabels = listOf(
        stringResource(R.string.analytics_day_sun),
        stringResource(R.string.analytics_day_mon),
        stringResource(R.string.analytics_day_tue),
        stringResource(R.string.analytics_day_wed),
        stringResource(R.string.analytics_day_thu),
        stringResource(R.string.analytics_day_fri),
        stringResource(R.string.analytics_day_sat)
    )
    val selectedDay = days.firstOrNull { it.dayStartMillis == selectedDayMillis }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Month Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier.testTag("analytics_calendar_prev")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.analytics_prev_month)
                )
            }
            Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.testTag("analytics_calendar_next")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.analytics_next_month)
                )
            }
        }

        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Calendar grid rows
        val rows = days.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { day ->
                        val isSelected = day.dayStartMillis == selectedDayMillis
                        val fillAlpha = when {
                            !day.isInCurrentMonth || day.isFuture -> 0.0f
                            day.categoryCount == 0 -> 0.0f
                            day.categoryCount == 1 -> 0.16f
                            day.categoryCount == 2 -> 0.30f
                            day.categoryCount == 3 -> 0.48f
                            else -> 0.72f
                        }
                        val cellColor = if (fillAlpha > 0f) {
                            MaterialTheme.colorScheme.primary.copy(alpha = fillAlpha)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val borderColor = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            day.isToday -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cellColor)
                                .clickable(enabled = day.isInCurrentMonth) { onSelectDay(day) }
                                .semantics {
                                    contentDescription = "${day.fullDateLabel}, ${day.categoryCount} categories"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Transparent,
                                border = BorderStroke(if (isSelected || day.isToday) 1.5.dp else 0.7.dp, borderColor),
                                modifier = Modifier.matchParentSize()
                            ) {}
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (day.isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = when {
                                        !day.isInCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                        day.categoryCount >= 4 -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                                if (day.isInCurrentMonth && day.categoryCount > 0) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (day.hasSleep) HabitDot(MaterialTheme.colorScheme.secondary)
                                        if (day.hasHydration || day.hasNutrition) HabitDot(MaterialTheme.colorScheme.primary)
                                        if (day.hasActivity) HabitDot(MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(MaterialTheme.colorScheme.secondary, stringResource(R.string.analytics_legend_vitals))
            LegendItem(MaterialTheme.colorScheme.primary, stringResource(R.string.analytics_legend_food_water))
            LegendItem(MaterialTheme.colorScheme.tertiary, stringResource(R.string.analytics_legend_activity))
        }

        // Selected day details
        AnimatedVisibility(visible = selectedDay != null) {
            selectedDay?.let { day ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = day.fullDateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (day.totalEntries == 0) {
                                    stringResource(R.string.analytics_no_data_day)
                                } else {
                                    stringResource(R.string.analytics_records_count, day.totalEntries)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HabitFlagPill(stringResource(R.string.analytics_cat_sleep), day.hasSleep)
                            HabitFlagPill(stringResource(R.string.analytics_cat_water), day.hasHydration)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HabitFlagPill(stringResource(R.string.analytics_cat_food), day.hasNutrition)
                            HabitFlagPill(stringResource(R.string.analytics_cat_activity), day.hasActivity)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitDot(color: Color) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HabitFlagPill(label: String, logged: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (logged) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (logged) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyChartState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
