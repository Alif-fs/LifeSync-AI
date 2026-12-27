package com.example.data.streak

import com.example.data.analytics.AnalyticsEngine
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StreakDayStatus(
    val dayStartMillis: Long,
    val shortLabel: String,
    val isLogged: Boolean,
    val isToday: Boolean,
    val categoryCount: Int
)

data class CategoryStreaks(
    val sleepDays: Int = 0,
    val hydrationDays: Int = 0,
    val nutritionDays: Int = 0,
    val activityDays: Int = 0
)

data class StreakSnapshot(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val loggedToday: Boolean = false,
    val isAtRiskToday: Boolean = false,
    val totalActiveDays: Int = 0,
    val last14Days: List<StreakDayStatus> = emptyList(),
    val nextMilestoneDays: Int = 3,
    val milestoneProgress: Float = 0f,
    val unlockedMilestones: List<Int> = emptyList(),
    val categoryStreaks: CategoryStreaks = CategoryStreaks()
)

/**
 * Computes honest daily wellness streaks strictly from real recorded database entries.
 * Never fabricates activity days. Excludes removed Heart Rate and Oxygen record types.
 */
object StreakEngine {

    val MILESTONES: List<Int> = listOf(3, 7, 14, 30, 60, 100, 180, 365)

    fun compute(
        healthMetrics: List<HealthMetricDto>,
        nutritionLogs: List<NutritionLogDto>,
        activityLogs: List<ActivityLogDto>,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): StreakSnapshot {
        val todayStart = AnalyticsEngine.startOfDayMillis(nowMillis)
        val activeHealth = healthMetrics.filterNot { HealthMetricType.isRemoved(it.metricType) }

        val sleepDays = activeHealth
            .filter { it.metricType == HealthMetricType.SLEEP_HOURS.name }
            .mapTo(hashSetOf()) { AnalyticsEngine.startOfDayMillis(it.recordedMillis()) }
        val healthDays = activeHealth
            .mapTo(hashSetOf()) { AnalyticsEngine.startOfDayMillis(it.recordedMillis()) }
        val hydrationDays = nutritionLogs
            .filter { it.mealType == MealType.WATER.name || (it.waterMl ?: 0.0) > 0.0 }
            .mapTo(hashSetOf()) { AnalyticsEngine.startOfDayMillis(it.recordedMillis()) }
        val nutritionDays = nutritionLogs
            .filter { it.mealType != MealType.WATER.name }
            .mapTo(hashSetOf()) { AnalyticsEngine.startOfDayMillis(it.recordedMillis()) }
        val activityDays = activityLogs
            .mapTo(hashSetOf()) { AnalyticsEngine.startOfDayMillis(it.recordedMillis()) }

        // Remove invalid epoch-0 timestamps if any deserialized record lacked a timestamp
        listOf(sleepDays, healthDays, hydrationDays, nutritionDays, activityDays).forEach { set ->
            set.removeIf { it <= 0L || it > AnalyticsEngine.addDays(todayStart, 1) }
        }

        val allActiveDays = HashSet<Long>().apply {
            addAll(healthDays)
            addAll(hydrationDays)
            addAll(nutritionDays)
            addAll(activityDays)
        }

        val loggedToday = todayStart in allActiveDays
        val yesterdayStart = AnalyticsEngine.addDays(todayStart, -1)
        val currentStreak = computeCurrentStreak(allActiveDays, todayStart)
        val isAtRiskToday = !loggedToday && yesterdayStart in allActiveDays
        val longestStreak = maxOf(currentStreak, computeLongestStreak(allActiveDays))

        val dayLabelFmt = SimpleDateFormat("EEEEE", locale)
        val last14 = (13 downTo 0).map { daysAgo ->
            val day = AnalyticsEngine.addDays(todayStart, -daysAgo)
            val catCount = listOf(
                day in sleepDays,
                day in hydrationDays,
                day in nutritionDays,
                day in activityDays
            ).count { it }
            StreakDayStatus(
                dayStartMillis = day,
                shortLabel = dayLabelFmt.format(Date(day)).ifBlank { "•" },
                isLogged = day in allActiveDays,
                isToday = day == todayStart,
                categoryCount = catCount
            )
        }

        val unlocked = MILESTONES.filter { longestStreak >= it }
        val nextMilestone = MILESTONES.firstOrNull { it > currentStreak } ?: MILESTONES.last()
        val prevMilestone = MILESTONES.lastOrNull { it <= currentStreak } ?: 0
        val milestoneProgress = if (currentStreak >= MILESTONES.last()) {
            1f
        } else {
            val span = (nextMilestone - prevMilestone).coerceAtLeast(1)
            ((currentStreak - prevMilestone).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        return StreakSnapshot(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            loggedToday = loggedToday,
            isAtRiskToday = isAtRiskToday,
            totalActiveDays = allActiveDays.size,
            last14Days = last14,
            nextMilestoneDays = nextMilestone,
            milestoneProgress = milestoneProgress,
            unlockedMilestones = unlocked,
            categoryStreaks = CategoryStreaks(
                sleepDays = computeCurrentStreak(sleepDays, todayStart),
                hydrationDays = computeCurrentStreak(hydrationDays, todayStart),
                nutritionDays = computeCurrentStreak(nutritionDays, todayStart),
                activityDays = computeCurrentStreak(activityDays, todayStart)
            )
        )
    }

    private fun computeCurrentStreak(activeDays: Set<Long>, todayStart: Long): Int {
        if (activeDays.isEmpty()) return 0
        val startCursor = when {
            todayStart in activeDays -> todayStart
            AnalyticsEngine.addDays(todayStart, -1) in activeDays -> AnalyticsEngine.addDays(todayStart, -1)
            else -> return 0
        }
        var count = 0
        var cursor = startCursor
        while (cursor in activeDays && count < 3660) {
            count++
            cursor = AnalyticsEngine.addDays(cursor, -1)
        }
        return count
    }

    private fun computeLongestStreak(activeDays: Set<Long>): Int {
        if (activeDays.isEmpty()) return 0
        val sorted = activeDays.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            val expectedNext = AnalyticsEngine.addDays(sorted[i - 1], 1)
            if (sorted[i] == expectedNext) {
                run++
                if (run > best) best = run
            } else if (sorted[i] != sorted[i - 1]) {
                run = 1
            }
        }
        return best
    }

    private fun HealthMetricDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun NutritionLogDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun ActivityLogDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L
}
