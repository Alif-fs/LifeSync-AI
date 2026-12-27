package com.example

import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.AnalyticsExporter
import com.example.data.analytics.AnalyticsRangePreset
import com.example.data.analytics.ExportFormat
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.google.firebase.Timestamp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnalyticsEngineTest {

    private fun ts(dayStartMillis: Long, hourOffset: Int = 10): Timestamp =
        Timestamp(Date(dayStartMillis + hourOffset * 3_600_000L))

    @Test
    fun weeklyReportKeepsMissingDaysNullAndComputesHonestComparisons() {
        val now = AnalyticsEngine.startOfDayMillis(1_760_000_000_000L) + 12 * 3_600_000L
        val today = AnalyticsEngine.startOfDayMillis(now)
        val twoDaysAgo = AnalyticsEngine.addDays(today, -2)
        val nineDaysAgo = AnalyticsEngine.addDays(today, -9) // Previous 7-day period

        val health = listOf(
            HealthMetricDto(
                id = "s1",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 8.0,
                unit = "hrs",
                source = DataSource.PHONE_MANUAL.name,
                createdAt = ts(today, 7)
            ),
            HealthMetricDto(
                id = "s2",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 6.0,
                unit = "hrs",
                source = DataSource.WEAR_OS.name,
                createdAt = ts(twoDaysAgo, 7)
            ),
            HealthMetricDto(
                id = "s_prev",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 5.0,
                unit = "hrs",
                source = DataSource.PHONE_MANUAL.name,
                createdAt = ts(nineDaysAgo, 7)
            ),
            HealthMetricDto(
                id = "hr1",
                metricType = HealthMetricType.HEART_RATE.name,
                value = 64.0,
                unit = "bpm",
                createdAt = ts(today, 8)
            ),
            HealthMetricDto(
                id = "hr2",
                metricType = HealthMetricType.HEART_RATE.name,
                value = 84.0,
                unit = "bpm",
                createdAt = ts(today, 14)
            )
        )

        val nutrition = listOf(
            NutritionLogDto(
                id = "w1",
                title = "Water",
                mealType = MealType.WATER.name,
                waterMl = 500.0,
                createdAt = ts(today, 9)
            ),
            NutritionLogDto(
                id = "m1",
                title = "=SUM(A1:A2), Rice & Dal",
                mealType = MealType.LUNCH.name,
                calories = 520.0,
                proteinGrams = 22.0,
                carbsGrams = 68.0,
                fatGrams = 14.0,
                fiberGrams = 7.0,
                createdAt = ts(today, 13)
            )
        )

        val activity = listOf(
            ActivityLogDto(
                id = "a1",
                title = "Morning Walk",
                activityType = ActivityType.WALKING.name,
                durationMinutes = 40,
                steps = 4800,
                distanceKm = 3.2,
                createdAt = ts(twoDaysAgo, 7)
            )
        )

        val snapshot = AnalyticsEngine.buildSnapshot(
            healthMetrics = health,
            nutritionLogs = nutrition,
            activityLogs = activity,
            preset = AnalyticsRangePreset.WEEKLY,
            locale = Locale.US,
            nowMillis = now
        )

        // Removed Heart Rate records must be excluded from active analytics
        assertEquals(7, snapshot.range.dayCount)
        assertEquals(7, snapshot.sleepSeries.size)
        // Missing days must be null, never zero-filled
        assertEquals(5, snapshot.sleepSeries.count { it.value == null })
        assertEquals(7.0, snapshot.sleepStats.average ?: 0.0, 0.01)
        assertEquals(2, snapshot.sleepCoverage.daysWithData)
        assertTrue(snapshot.sleepCoverage.isPartial)

        // Period-over-period comparison: current 7.0 vs previous 5.0 => +40%
        assertTrue(snapshot.sleepComparison.hasBothPeriods)
        assertEquals(40.0, snapshot.sleepComparison.deltaPercent ?: 0.0, 0.01)

        // Daily overview reflects today's entries accurately
        assertEquals(8.0, snapshot.dailyOverview.latestSleepHours ?: 0.0, 0.01)
        assertEquals(500.0, snapshot.dailyOverview.totalWaterMl, 0.01)
        assertEquals(520.0, snapshot.dailyOverview.totalCaloriesKcal, 0.01)
        assertEquals(0, snapshot.dailyOverview.totalActiveMinutes)

        // Macro totals
        assertEquals(22.0, snapshot.nutritionTotalProteinG ?: 0.0, 0.01)
        assertEquals(7.0, snapshot.nutritionTotalFiberG ?: 0.0, 0.01)

        // Missing/incomplete data flags (Sleep, Hydration, Nutrition, Activity)
        assertEquals(4, snapshot.missingOrIncompleteFlags.size)

        // Habit calendar marks today with sleep, hydration, nutrition (not activity)
        val todayCell = snapshot.habitCalendarDays.firstOrNull { it.isToday }
        assertNotNull(todayCell)
        assertTrue(todayCell!!.hasSleep)
        assertTrue(todayCell.hasHydration)
        assertTrue(todayCell.hasNutrition)
        assertFalse(todayCell.hasActivity)
        assertEquals(3, todayCell.categoryCount)

        // JSON export checks: disclaimer, missing flags, explicit null gaps
        val jsonStr = AnalyticsExporter.toJson(snapshot)
        val json = JSONObject(jsonStr)
        assertTrue(json.getString("disclaimer").contains("Not a clinical risk score"))
        assertEquals(4, json.getJSONArray("missingOrIncompleteData").length())
        val sleepArr = json.getJSONObject("dailySeries").getJSONArray("sleep")
        assertTrue(sleepArr.getJSONObject(0).isNull("value"))
        assertTrue(sleepArr.getJSONObject(0).getBoolean("missing"))

        // CSV export checks: formula-injection neutralized and RFC-4180 escaped
        val csv = AnalyticsExporter.toCsv(snapshot)
        assertTrue(csv.contains("Not a clinical risk score"))
        assertTrue(csv.contains("INCOMPLETE"))
        assertFalse(csv.contains(",=SUM(A1:A2)"))
        assertEquals("\"'=SUM(A1:A2), Rice & Dal\"", AnalyticsExporter.escapeCsv("=SUM(A1:A2), Rice & Dal"))
        assertTrue(AnalyticsExporter.buildSuggestedFileName(snapshot, ExportFormat.CSV).endsWith(".csv"))
        assertTrue(AnalyticsExporter.buildSuggestedFileName(snapshot, ExportFormat.JSON).endsWith(".json"))
    }

    @Test
    fun emptyDatabaseReportsMissingCategoriesWithoutInventedData() {
        val snapshot = AnalyticsEngine.buildSnapshot(
            healthMetrics = emptyList(),
            nutritionLogs = emptyList(),
            activityLogs = emptyList(),
            preset = AnalyticsRangePreset.MONTHLY,
            locale = Locale.US
        )
        assertEquals(30, snapshot.range.dayCount)
        assertEquals(0, snapshot.totalRecordsInRange)
        assertTrue(snapshot.sleepCoverage.isMissing)
        assertTrue(snapshot.hydrationCoverage.isMissing)
        assertTrue(snapshot.nutritionCoverage.isMissing)
        assertTrue(snapshot.activityCoverage.isMissing)
        assertEquals(4, snapshot.missingOrIncompleteFlags.count { it.isCompletelyMissing })
        assertNull(snapshot.sleepStats.average)
        assertNull(snapshot.nutritionTotalProteinG)
    }

    @Test
    fun customDateRangeReversesSwappedEndpointsCleanly() {
        val today = AnalyticsEngine.startOfDayMillis(1_760_000_000_000L)
        val fiveDaysAgo = AnalyticsEngine.addDays(today, -4)
        val range = AnalyticsEngine.buildRange(
            preset = AnalyticsRangePreset.CUSTOM,
            nowMillis = today,
            customStartMillis = today,
            customEndMillis = fiveDaysAgo
        )
        assertEquals(5, range.dayCount)
        assertEquals(fiveDaysAgo, range.startDayMillis)
        assertEquals(today, range.endDayMillis)
    }
}
