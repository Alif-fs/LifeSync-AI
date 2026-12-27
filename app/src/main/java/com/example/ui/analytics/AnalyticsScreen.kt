package com.example.ui.analytics

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.preferences.UnitSystem
import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.AnalyticsExporter
import com.example.data.analytics.AnalyticsRangePreset
import com.example.data.analytics.AnalyticsReportSnapshot
import com.example.data.analytics.ExportFormat
import com.example.ui.components.BiometricCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.AnalyticsControlState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class StatisticsTab {
    SUMMARY,
    SLEEP,
    TRENDS,
    HISTORY,
    CALENDAR,
    EXPORT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    snapshot: AnalyticsReportSnapshot,
    controlState: AnalyticsControlState,
    unitSystem: UnitSystem,
    onSelectPreset: (AnalyticsRangePreset) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onShiftCalendarMonth: (Int) -> Unit,
    onSelectCalendarDay: (Long?) -> Unit,
    onExportToUri: (android.net.Uri, ExportFormat, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableStateOf(StatisticsTab.SUMMARY) }
    val exportErrorMsg = stringResource(R.string.analytics_export_error)

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.CSV.mimeType)
    ) { uri ->
        if (uri != null) {
            onExportToUri(uri, ExportFormat.CSV, exportErrorMsg)
        }
    }
    val jsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.JSON.mimeType)
    ) { uri ->
        if (uri != null) {
            onExportToUri(uri, ExportFormat.JSON, exportErrorMsg)
        }
    }

    val dateLabelFmt = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }
    val rowTimeFmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }
    val rangeLabel = if (snapshot.range.dayCount == 1) {
        dateLabelFmt.format(Date(snapshot.range.startDayMillis))
    } else {
        "${dateLabelFmt.format(Date(snapshot.range.startDayMillis))} – ${dateLabelFmt.format(Date(snapshot.range.endDayMillis))}"
    }

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sUtc = pickerState.selectedStartDateMillis
                        val eUtc = pickerState.selectedEndDateMillis ?: sUtc
                        if (sUtc != null && eUtc != null) {
                            onSelectCustomRange(utcMidnightToLocal(sUtc), utcMidnightToLocal(eUtc))
                        }
                        showDatePicker = false
                    },
                    enabled = pickerState.selectedStartDateMillis != null
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        text = stringResource(R.string.analytics_custom_range_title),
                        modifier = Modifier.padding(16.dp)
                    )
                },
                modifier = Modifier.height(420.dp)
            )
        }
    }

    val distanceUnit = if (unitSystem == UnitSystem.IMPERIAL) {
        stringResource(R.string.analytics_unit_mi)
    } else {
        stringResource(R.string.common_unit_km)
    }
    val distanceValue = if (unitSystem == UnitSystem.IMPERIAL) {
        snapshot.activityTotalDistanceKm * 0.621371
    } else {
        snapshot.activityTotalDistanceKm
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Calm pinned controls header: title, range presets, and smooth tab strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(
                title = stringResource(R.string.analytics_title),
                subtitle = rangeLabel
            )

            // Date Range Preset Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RangePresetChip(
                    selected = controlState.preset == AnalyticsRangePreset.DAILY,
                    label = stringResource(R.string.analytics_range_daily),
                    testTag = "analytics_preset_daily",
                    onClick = { onSelectPreset(AnalyticsRangePreset.DAILY) }
                )
                RangePresetChip(
                    selected = controlState.preset == AnalyticsRangePreset.WEEKLY,
                    label = stringResource(R.string.analytics_range_weekly),
                    testTag = "analytics_preset_weekly",
                    onClick = { onSelectPreset(AnalyticsRangePreset.WEEKLY) }
                )
                RangePresetChip(
                    selected = controlState.preset == AnalyticsRangePreset.MONTHLY,
                    label = stringResource(R.string.analytics_range_monthly),
                    testTag = "analytics_preset_monthly",
                    onClick = { onSelectPreset(AnalyticsRangePreset.MONTHLY) }
                )
                FilterChip(
                    selected = controlState.preset == AnalyticsRangePreset.CUSTOM,
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.analytics_range_custom)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("analytics_preset_custom")
                )
            }

            // Smooth Pill Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatisticsTab.entries.forEach { tab ->
                    val label = when (tab) {
                        StatisticsTab.SUMMARY -> stringResource(R.string.analytics_tab_summary)
                        StatisticsTab.SLEEP -> stringResource(R.string.analytics_tab_sleep)
                        StatisticsTab.TRENDS -> stringResource(R.string.analytics_tab_trends)
                        StatisticsTab.HISTORY -> stringResource(R.string.analytics_tab_history)
                        StatisticsTab.CALENDAR -> stringResource(R.string.analytics_tab_calendar)
                        StatisticsTab.EXPORT -> stringResource(R.string.analytics_tab_export)
                    }
                    StatisticsTabPill(
                        label = label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        testTag = "analytics_tab_${tab.name.lowercase(Locale.ROOT)}"
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220)) + slideInVertically(animationSpec = tween(220)) { it / 18 })
                    .togetherWith(fadeOut(animationSpec = tween(160)))
            },
            label = "statistics_tab_transition",
            modifier = Modifier.weight(1f)
        ) { tab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (tab) {
                    StatisticsTab.SUMMARY -> {
                        item(key = "disclaimer") {
                            NonClinicalDisclaimerBanner()
                        }

                        item(key = "daily_overview") {
                            DailyHealthOverviewCard(overview = snapshot.dailyOverview)
                        }

                        item(key = "sleep_shortcut") {
                            BiometricCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeTab = StatisticsTab.SLEEP }
                                    .testTag("analytics_open_sleep_tab_card"),
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bedtime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = stringResource(R.string.analytics_sleep_open_card_title),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.analytics_sleep_open_card_sub),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    val avgText = snapshot.sleepAdvanced.averageHours?.let {
                                        com.example.data.sleep.SleepTrackerEngine.formatHoursMinutes(it)
                                    } ?: stringResource(R.string.common_no_data_dash)
                                    Text(
                                        text = avgText,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (snapshot.missingOrIncompleteFlags.isNotEmpty()) {
                            item(key = "missing_flags") {
                                MissingDataSummaryCard(flags = snapshot.missingOrIncompleteFlags)
                            }
                        }

                        item(key = "comparisons") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                                        title = stringResource(R.string.analytics_comparison_title),
                                        subtitle = stringResource(
                                            R.string.analytics_comparison_subtitle,
                                            snapshot.range.dayCount
                                        )
                                    )
                                    ComparisonRowItem(
                                        label = stringResource(R.string.analytics_cat_sleep),
                                        unit = stringResource(R.string.common_unit_hours),
                                        comparison = snapshot.sleepComparison,
                                        decimals = 1
                                    )
                                    ComparisonRowItem(
                                        label = stringResource(R.string.analytics_cat_water),
                                        unit = stringResource(R.string.common_unit_ml),
                                        comparison = snapshot.hydrationComparison,
                                        decimals = 0
                                    )
                                    ComparisonRowItem(
                                        label = stringResource(R.string.analytics_cat_food),
                                        unit = stringResource(R.string.common_unit_kcal),
                                        comparison = snapshot.nutritionComparison,
                                        decimals = 0
                                    )
                                    ComparisonRowItem(
                                        label = stringResource(R.string.analytics_cat_activity),
                                        unit = stringResource(R.string.common_unit_min),
                                        comparison = snapshot.activityComparison,
                                        decimals = 0
                                    )
                                }
                            }
                        }
                    }

                    StatisticsTab.SLEEP -> {
                        sleepStatisticsTabItems(snapshot = snapshot)
                    }

                    StatisticsTab.TRENDS -> {
                        item(key = "sleep_chart") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.Rounded.Bedtime,
                                        title = stringResource(R.string.analytics_sleep_trend_title),
                                        subtitle = snapshot.sleepStats.average?.let {
                                            "${stringResource(R.string.analytics_avg_prefix)}: ${AnalyticsEngine.formatCompact(it, 1)} ${stringResource(R.string.common_unit_hours)}"
                                        } ?: stringResource(R.string.analytics_no_records_range)
                                    )
                                    CoverageBadgeRow(coverage = snapshot.sleepCoverage)
                                    InteractiveTrendLineChart(
                                        points = snapshot.sleepSeries,
                                        unitLabel = stringResource(R.string.common_unit_hours),
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        showMinMaxBand = false,
                                        chartDescription = stringResource(R.string.analytics_sleep_trend_title),
                                        missingLabel = stringResource(R.string.analytics_no_data_day),
                                        decimals = 1
                                    )
                                }
                            }
                        }

                        item(key = "hydration_chart") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.Rounded.WaterDrop,
                                        title = stringResource(R.string.analytics_hydration_title),
                                        subtitle = if (snapshot.hydrationStats.count > 0) {
                                            "${stringResource(R.string.analytics_total_prefix)}: ${AnalyticsEngine.formatCompact(snapshot.hydrationStats.sum, 0)} ${stringResource(R.string.common_unit_ml)}"
                                        } else {
                                            stringResource(R.string.analytics_no_records_range)
                                        }
                                    )
                                    CoverageBadgeRow(coverage = snapshot.hydrationCoverage)
                                    InteractiveBarTrendChart(
                                        points = snapshot.hydrationSeries,
                                        unitLabel = stringResource(R.string.common_unit_ml),
                                        barColor = MaterialTheme.colorScheme.tertiary,
                                        chartDescription = stringResource(R.string.analytics_hydration_title),
                                        missingLabel = stringResource(R.string.analytics_no_data_day),
                                        decimals = 0
                                    )
                                }
                            }
                        }

                        item(key = "nutrition_chart") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.Rounded.Restaurant,
                                        title = stringResource(R.string.analytics_nutrition_title),
                                        subtitle = if (snapshot.nutritionStats.count > 0) {
                                            "${stringResource(R.string.analytics_total_prefix)}: ${AnalyticsEngine.formatCompact(snapshot.nutritionStats.sum, 0)} ${stringResource(R.string.common_unit_kcal)}"
                                        } else {
                                            stringResource(R.string.analytics_no_records_range)
                                        }
                                    )
                                    CoverageBadgeRow(coverage = snapshot.nutritionCoverage)
                                    InteractiveBarTrendChart(
                                        points = snapshot.nutritionSeries,
                                        unitLabel = stringResource(R.string.common_unit_kcal),
                                        barColor = MaterialTheme.colorScheme.primary,
                                        chartDescription = stringResource(R.string.analytics_nutrition_title),
                                        missingLabel = stringResource(R.string.analytics_no_data_day),
                                        decimals = 0
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val dash = stringResource(R.string.common_no_data_dash)
                                        MacroChip(
                                            stringResource(R.string.scanner_macro_protein),
                                            snapshot.nutritionTotalProteinG?.let { "${AnalyticsEngine.formatCompact(it, 0)}g" } ?: dash,
                                            Modifier.weight(1f)
                                        )
                                        MacroChip(
                                            stringResource(R.string.scanner_macro_carbs),
                                            snapshot.nutritionTotalCarbsG?.let { "${AnalyticsEngine.formatCompact(it, 0)}g" } ?: dash,
                                            Modifier.weight(1f)
                                        )
                                        MacroChip(
                                            stringResource(R.string.scanner_macro_fat),
                                            snapshot.nutritionTotalFatG?.let { "${AnalyticsEngine.formatCompact(it, 0)}g" } ?: dash,
                                            Modifier.weight(1f)
                                        )
                                        MacroChip(
                                            stringResource(R.string.scanner_macro_fiber),
                                            snapshot.nutritionTotalFiberG?.let { "${AnalyticsEngine.formatCompact(it, 0)}g" } ?: dash,
                                            Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "activity_chart") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                                        title = stringResource(R.string.analytics_activity_title),
                                        subtitle = if (snapshot.activityStats.count > 0) {
                                            "${AnalyticsEngine.formatCompact(snapshot.activityStats.sum, 0)} ${stringResource(R.string.common_unit_min)} · ${snapshot.activityTotalSteps} ${stringResource(R.string.common_unit_steps)} · ${AnalyticsEngine.formatCompact(distanceValue, 1)} $distanceUnit"
                                        } else {
                                            stringResource(R.string.analytics_no_records_range)
                                        }
                                    )
                                    CoverageBadgeRow(coverage = snapshot.activityCoverage)
                                    InteractiveBarTrendChart(
                                        points = snapshot.activitySeries,
                                        unitLabel = stringResource(R.string.common_unit_min),
                                        barColor = MaterialTheme.colorScheme.secondary,
                                        chartDescription = stringResource(R.string.analytics_activity_title),
                                        missingLabel = stringResource(R.string.analytics_no_data_day),
                                        decimals = 0
                                    )
                                }
                            }
                        }
                    }

                    StatisticsTab.HISTORY -> {
                        item(key = "hydration_history") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.Rounded.WaterDrop,
                                        title = stringResource(R.string.analytics_hydration_title),
                                        subtitle = stringResource(R.string.analytics_records_count, snapshot.hydrationHistory.size)
                                    )
                                    if (snapshot.hydrationHistory.isEmpty()) {
                                        EmptyHistoryNote()
                                    } else {
                                        snapshot.hydrationHistory.forEachIndexed { idx, w ->
                                            if (idx > 0) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                            }
                                            HistoryRow(
                                                title = w.title,
                                                timestamp = w.createdAt?.toDate()?.let { rowTimeFmt.format(it) }.orEmpty(),
                                                value = "${AnalyticsEngine.formatCompact(w.waterMl ?: 0.0, 0)} ${stringResource(R.string.common_unit_ml)}"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "nutrition_history") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.Rounded.Restaurant,
                                        title = stringResource(R.string.analytics_nutrition_title),
                                        subtitle = stringResource(R.string.analytics_records_count, snapshot.nutritionHistory.size)
                                    )
                                    if (snapshot.nutritionHistory.isEmpty()) {
                                        EmptyHistoryNote()
                                    } else {
                                        snapshot.nutritionHistory.forEachIndexed { idx, meal ->
                                            if (idx > 0) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                            }
                                            HistoryRow(
                                                title = meal.title,
                                                timestamp = meal.createdAt?.toDate()?.let { rowTimeFmt.format(it) }.orEmpty(),
                                                value = "${AnalyticsEngine.formatCompact(meal.calories, 0)} ${stringResource(R.string.common_unit_kcal)}"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "activity_history") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                                        title = stringResource(R.string.analytics_activity_title),
                                        subtitle = stringResource(R.string.analytics_records_count, snapshot.activityHistory.size)
                                    )
                                    if (snapshot.activityHistory.isEmpty()) {
                                        EmptyHistoryNote()
                                    } else {
                                        snapshot.activityHistory.forEachIndexed { idx, session ->
                                            if (idx > 0) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                            }
                                            HistoryRow(
                                                title = session.title,
                                                timestamp = "${session.createdAt?.toDate()?.let { rowTimeFmt.format(it) }.orEmpty()} · ${session.source}",
                                                value = "${session.durationMinutes} ${stringResource(R.string.common_unit_min)}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StatisticsTab.CALENDAR -> {
                        item(key = "habit_calendar") {
                            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SectionCardTitle(
                                        icon = Icons.Rounded.CalendarMonth,
                                        title = stringResource(R.string.analytics_habit_calendar_title),
                                        subtitle = stringResource(R.string.analytics_habit_calendar_subtitle)
                                    )
                                    HabitCalendarGrid(
                                        monthTitle = snapshot.calendarMonthTitle,
                                        days = snapshot.habitCalendarDays,
                                        selectedDayMillis = controlState.selectedDayMillis,
                                        onSelectDay = { onSelectCalendarDay(it.dayStartMillis) },
                                        onPreviousMonth = { onShiftCalendarMonth(-1) },
                                        onNextMonth = { onShiftCalendarMonth(1) }
                                    )
                                }
                            }
                        }
                    }

                    StatisticsTab.EXPORT -> {
                        item(key = "export_card") {
                            ExportActionsCard(
                                exportState = controlState.exportState,
                                onExportCsv = {
                                    val fileName = AnalyticsExporter.buildSuggestedFileName(snapshot, ExportFormat.CSV)
                                    csvLauncher.launch(fileName)
                                },
                                onExportJson = {
                                    val fileName = AnalyticsExporter.buildSuggestedFileName(snapshot, ExportFormat.JSON)
                                    jsonLauncher.launch(fileName)
                                }
                            )
                        }

                        item(key = "export_disclaimer") {
                            NonClinicalDisclaimerBanner()
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun RangePresetChip(
    selected: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun StatisticsTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor: Color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor: Color = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (selected) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f))
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        contentColor = contentColor,
        border = border,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun EmptyHistoryNote() {
    Text(
        text = stringResource(R.string.analytics_history_empty),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun SectionCardTitle(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MacroChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryRow(title: String, timestamp: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (timestamp.isNotBlank()) {
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun utcMidnightToLocal(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val localCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return localCal.timeInMillis
}
