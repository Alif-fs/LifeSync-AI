package com.example.data.analytics

import com.example.data.remote.ActivityLogDto
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.NutritionLogDto

enum class AnalyticsRangePreset {
    DAILY,
    WEEKLY,
    MONTHLY,
    CUSTOM
}

data class DateRangeWindow(
    val startDayMillis: Long,
    val endDayMillis: Long,
    val endExclusiveMillis: Long,
    val dayCount: Int,
    val preset: AnalyticsRangePreset
)

data class MetricCoverage(
    val daysWithData: Int,
    val totalDays: Int,
    val recordCount: Int
) {
    val isMissing: Boolean get() = recordCount == 0
    val isPartial: Boolean get() = recordCount > 0 && daysWithData < totalDays
    val completenessPercent: Int
        get() = if (totalDays <= 0) 0 else ((daysWithData.toDouble() / totalDays) * 100.0).toInt().coerceIn(0, 100)
}

data class DailyMetricPoint(
    val dayStartMillis: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val value: Double?,
    val minValue: Double? = null,
    val maxValue: Double? = null,
    val secondaryValue: Double? = null,
    val recordCount: Int = 0,
    val sources: Set<String> = emptySet()
)

data class MetricStats(
    val count: Int,
    val sum: Double,
    val average: Double?,
    val min: Double?,
    val max: Double?,
    val latestValue: Double?,
    val latestTimestampMillis: Long?
)

data class MetricComparison(
    val currentAverage: Double?,
    val previousAverage: Double?,
    val deltaAbsolute: Double?,
    val deltaPercent: Double?,
    val currentRecordCount: Int,
    val previousRecordCount: Int
) {
    val hasBothPeriods: Boolean get() = currentAverage != null && previousAverage != null
}

data class DailyOverviewSummary(
    val dayLabel: String,
    val latestSleepHours: Double?,
    val latestWeightKg: Double?,
    val latestBpSystolic: Double?,
    val latestBpDiastolic: Double?,
    val totalCaloriesKcal: Double,
    val mealCount: Int,
    val totalWaterMl: Double,
    val waterEntryCount: Int,
    val totalActiveMinutes: Int,
    val totalSteps: Int,
    val activityCount: Int,
    val recordedTodayCount: Int
)

data class HabitDaySummary(
    val dayStartMillis: Long,
    val dayOfMonth: Int,
    val fullDateLabel: String,
    val hasSleep: Boolean,
    val hasHydration: Boolean,
    val hasNutrition: Boolean,
    val hasActivity: Boolean,
    val totalEntries: Int,
    val isInCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
) {
    val categoryCount: Int
        get() = listOf(hasSleep, hasHydration, hasNutrition, hasActivity).count { it }
}

data class MissingDataFlag(
    val categoryKey: String,
    val daysWithData: Int,
    val totalDays: Int,
    val isCompletelyMissing: Boolean
)

data class SleepQualityBucket(
    val quality: com.example.data.sleep.SleepQuality,
    val count: Int
)

data class SleepNightSummary(
    val id: String,
    val dayStartMillis: Long,
    val dateLabel: String,
    val durationHours: Double,
    val bedTimeMinutes: Int?,
    val wakeTimeMinutes: Int?,
    val quality: com.example.data.sleep.SleepQuality?,
    val wakeUpsCount: Int,
    val isNap: Boolean,
    val userNote: String?,
    val metGoal: Boolean
)

data class AdvancedSleepStatistics(
    val goalHours: Double = 8.0,
    val mainNightsCount: Int = 0,
    val daysLoggedCount: Int = 0,
    val totalDaysInRange: Int = 0,
    val missingDaysCount: Int = 0,
    val onTargetNights: Int = 0,
    val averageHours: Double? = null,
    val totalBalanceHours: Double? = null,
    val averageDeltaVsGoalHours: Double? = null,
    val shortestNight: SleepNightSummary? = null,
    val longestNight: SleepNightSummary? = null,
    val avgBedTimeMinutes: Int? = null,
    val avgWakeTimeMinutes: Int? = null,
    val consistencyPercent: Int? = null,
    val averageQuality: Double? = null,
    val ratedNightsCount: Int = 0,
    val qualityDistribution: List<SleepQualityBucket> = emptyList(),
    val totalWakeUps: Int = 0,
    val napCount: Int = 0,
    val totalNapHours: Double = 0.0,
    val nights: List<SleepNightSummary> = emptyList()
) {
    val goalAttainmentPercent: Int
        get() = if (mainNightsCount <= 0) 0 else ((onTargetNights.toDouble() / mainNightsCount) * 100.0).toInt().coerceIn(0, 100)
}

data class AnalyticsReportSnapshot(
    val range: DateRangeWindow,
    val previousRange: DateRangeWindow,
    val calendarMonthTitle: String,
    val dailyOverview: DailyOverviewSummary,
    val sleepSeries: List<DailyMetricPoint>,
    val sleepStats: MetricStats,
    val sleepCoverage: MetricCoverage,
    val sleepComparison: MetricComparison,
    val sleepGoalHours: Double = 8.0,
    val sleepAdvanced: AdvancedSleepStatistics = AdvancedSleepStatistics(),
    val hydrationSeries: List<DailyMetricPoint>,
    val hydrationStats: MetricStats,
    val hydrationCoverage: MetricCoverage,
    val hydrationComparison: MetricComparison,
    val nutritionSeries: List<DailyMetricPoint>,
    val nutritionStats: MetricStats,
    val nutritionCoverage: MetricCoverage,
    val nutritionComparison: MetricComparison,
    val nutritionTotalProteinG: Double?,
    val nutritionTotalCarbsG: Double?,
    val nutritionTotalFatG: Double?,
    val nutritionTotalFiberG: Double?,
    val activitySeries: List<DailyMetricPoint>,
    val activityStats: MetricStats,
    val activityCoverage: MetricCoverage,
    val activityComparison: MetricComparison,
    val activityTotalSteps: Int,
    val activityTotalDistanceKm: Double,
    val habitCalendarDays: List<HabitDaySummary>,
    val activityHistory: List<ActivityLogDto>,
    val hydrationHistory: List<NutritionLogDto>,
    val nutritionHistory: List<NutritionLogDto>,
    val healthMetricsInRange: List<HealthMetricDto>,
    val missingOrIncompleteFlags: List<MissingDataFlag>,
    val totalRecordsInRange: Int,
    val totalRecordsInPreviousRange: Int,
    val activeDaysInRange: Int
)

enum class ExportFormat(val mimeType: String, val extension: String) {
    CSV("text/csv", "csv"),
    JSON("application/json", "json")
}
