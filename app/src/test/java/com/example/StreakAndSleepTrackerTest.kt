package com.example

import com.example.data.analytics.AnalyticsEngine
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.example.data.sleep.SleepEntryDetails
import com.example.data.sleep.SleepQuality
import com.example.data.sleep.SleepTrackerEngine
import com.example.data.streak.StreakEngine
import com.google.firebase.Timestamp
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
class StreakAndSleepTrackerTest {

    private fun ts(dayStartMillis: Long, hourOffset: Int = 9): Timestamp =
        Timestamp(Date(dayStartMillis + hourOffset * 3_600_000L))

    @Test
    fun streakEngineComputesCurrentLongestAtRiskAndExcludesRemovedMetrics() {
        val now = AnalyticsEngine.startOfDayMillis(1_760_000_000_000L) + 12 * 3_600_000L
        val today = AnalyticsEngine.startOfDayMillis(now)
        val d1 = AnalyticsEngine.addDays(today, -1)
        val d2 = AnalyticsEngine.addDays(today, -2)
        val d3 = AnalyticsEngine.addDays(today, -3)
        // Gap at d4
        val d5 = AnalyticsEngine.addDays(today, -5)
        val d6 = AnalyticsEngine.addDays(today, -6)
        val d7 = AnalyticsEngine.addDays(today, -7)
        val d8 = AnalyticsEngine.addDays(today, -8)

        val health = listOf(
            // Legacy HR/SpO2 on today must NOT keep streak alive or count as loggedToday
            HealthMetricDto(id = "hr_old", metricType = "HEART_RATE", value = 72.0, createdAt = ts(today)),
            HealthMetricDto(id = "spo2_old", metricType = "SPO2", value = 98.0, createdAt = ts(today)),
            HealthMetricDto(id = "s1", metricType = HealthMetricType.SLEEP_HOURS.name, value = 7.5, createdAt = ts(d1)),
            HealthMetricDto(id = "s2", metricType = HealthMetricType.SLEEP_HOURS.name, value = 8.0, createdAt = ts(d2)),
            HealthMetricDto(id = "s5", metricType = HealthMetricType.SLEEP_HOURS.name, value = 7.0, createdAt = ts(d5)),
            HealthMetricDto(id = "s6", metricType = HealthMetricType.SLEEP_HOURS.name, value = 7.0, createdAt = ts(d6)),
            HealthMetricDto(id = "s7", metricType = HealthMetricType.SLEEP_HOURS.name, value = 7.0, createdAt = ts(d7)),
            HealthMetricDto(id = "s8", metricType = HealthMetricType.SLEEP_HOURS.name, value = 7.0, createdAt = ts(d8))
        )
        val nutrition = listOf(
            NutritionLogDto(id = "w1", title = "Water", mealType = MealType.WATER.name, waterMl = 500.0, createdAt = ts(d1)),
            NutritionLogDto(id = "m1", title = "Lunch", mealType = MealType.LUNCH.name, calories = 500.0, createdAt = ts(d3))
        )
        val activity = listOf(
            ActivityLogDto(id = "a1", title = "Walk", activityType = ActivityType.WALKING.name, durationMinutes = 20, createdAt = ts(d1))
        )

        val snap = StreakEngine.compute(
            healthMetrics = health,
            nutritionLogs = nutrition,
            activityLogs = activity,
            locale = Locale.US,
            nowMillis = now
        )

        assertFalse(snap.loggedToday)
        assertTrue(snap.isAtRiskToday)
        assertEquals(3, snap.currentStreakDays) // d1, d2, d3
        assertEquals(4, snap.longestStreakDays) // d5, d6, d7, d8
        assertEquals(7, snap.totalActiveDays)
        assertEquals(14, snap.last14Days.size)
        assertTrue(snap.unlockedMilestones.contains(3))
        assertFalse(snap.unlockedMilestones.contains(7))
        assertEquals(7, snap.nextMilestoneDays)
        assertEquals(2, snap.categoryStreaks.sleepDays) // d1, d2
        assertEquals(1, snap.categoryStreaks.hydrationDays) // d1
        assertEquals(0, snap.categoryStreaks.nutritionDays) // only d3
        assertEquals(1, snap.categoryStreaks.activityDays) // d1
    }

    @Test
    fun streakEngineEmptyDatabaseReturnsZeroHonestStreak() {
        val snap = StreakEngine.compute(emptyList(), emptyList(), emptyList(), Locale.US)
        assertEquals(0, snap.currentStreakDays)
        assertEquals(0, snap.longestStreakDays)
        assertEquals(0, snap.totalActiveDays)
        assertFalse(snap.loggedToday)
        assertFalse(snap.isAtRiskToday)
        assertTrue(snap.unlockedMilestones.isEmpty())
        assertEquals(3, snap.nextMilestoneDays)
    }

    @Test
    fun sleepTrackerEngineHandlesMidnightWraparoundAndMetadataRoundTrip() {
        // 11:30 PM -> 7:15 AM = 7h 45m = 7.75 hrs
        val hours = SleepTrackerEngine.computeDurationHours(23 * 60 + 30, 7 * 60 + 15)
        assertEquals(7.75, hours, 0.001)
        assertEquals("7h 45m", SleepTrackerEngine.formatHoursMinutes(hours))
        assertEquals("11:30 PM", SleepTrackerEngine.formatDisplayTime(23 * 60 + 30))
        assertEquals("7:15 AM", SleepTrackerEngine.formatDisplayTime(7 * 60 + 15))
        assertEquals("12:00 AM", SleepTrackerEngine.formatDisplayTime(0))

        val details = SleepEntryDetails(
            bedTimeMinutes = 23 * 60 + 30,
            wakeTimeMinutes = 7 * 60 + 15,
            quality = SleepQuality.RESTFUL,
            wakeUpsCount = 2,
            isNap = false,
            userNote = "Felt refreshed after reading"
        )
        val encoded = SleepTrackerEngine.encodeNote(details)
        assertNotNull(encoded)
        assertTrue(encoded!!.length <= 200)

        val decoded = SleepTrackerEngine.parseNote(encoded)
        assertEquals(details.bedTimeMinutes, decoded.bedTimeMinutes)
        assertEquals(details.wakeTimeMinutes, decoded.wakeTimeMinutes)
        assertEquals(SleepQuality.RESTFUL, decoded.quality)
        assertEquals(2, decoded.wakeUpsCount)
        assertFalse(decoded.isNap)
        assertEquals("Felt refreshed after reading", decoded.userNote)

        // Legacy plain note parses safely
        val legacy = SleepTrackerEngine.parseNote("Slept ok")
        assertNull(legacy.bedTimeMinutes)
        assertNull(legacy.quality)
        assertEquals("Slept ok", legacy.userNote)

        // Long user note caps cleanly at 200 chars
        val veryLong = SleepTrackerEngine.encodeNote(details.copy(userNote = "a".repeat(300)))
        assertEquals(200, veryLong?.length)
    }

    @Test
    fun sleepInsightsComputesBalanceConsistencyAndAverageQuality() {
        val now = AnalyticsEngine.startOfDayMillis(1_760_000_000_000L) + 10 * 3_600_000L
        val today = AnalyticsEngine.startOfDayMillis(now)
        val yesterday = AnalyticsEngine.addDays(today, -1)

        val metrics = listOf(
            HealthMetricDto(
                id = "s1",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 8.0,
                unit = "hrs",
                note = SleepTrackerEngine.encodeNote(
                    SleepEntryDetails(bedTimeMinutes = 23 * 60, wakeTimeMinutes = 7 * 60, quality = SleepQuality.GREAT)
                ),
                createdAt = ts(today, 7)
            ),
            HealthMetricDto(
                id = "s2",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 7.0,
                unit = "hrs",
                note = SleepTrackerEngine.encodeNote(
                    SleepEntryDetails(bedTimeMinutes = 0, wakeTimeMinutes = 7 * 60, quality = SleepQuality.GOOD)
                ),
                createdAt = ts(yesterday, 7)
            ),
            // Nap should NOT disturb bedtime consistency or main sleep quality avg
            HealthMetricDto(
                id = "nap1",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 0.5,
                unit = "hrs",
                note = SleepTrackerEngine.encodeNote(
                    SleepEntryDetails(bedTimeMinutes = 14 * 60, wakeTimeMinutes = 14 * 60 + 30, quality = SleepQuality.FAIR, isNap = true)
                ),
                createdAt = ts(today, 14)
            )
        )

        val insights = SleepTrackerEngine.buildInsights(
            healthMetrics = metrics,
            goalHours = 8.0,
            locale = Locale.US,
            nowMillis = now
        )

        assertEquals(2, insights.nightsLogged7d)
        assertEquals(1, insights.onTargetNights7d) // today 8.5h >= 7.5h, yesterday 7.0h < 7.5h
        assertEquals(7.75, insights.averageHours7d ?: 0.0, 0.01)
        assertEquals(-0.5, insights.balanceHours7d ?: 0.0, 0.01) // (8.5-8) + (7.0-8) = -0.5
        assertEquals(4.0, insights.averageQuality7d ?: 0.0, 0.01) // (5 + 3) / 2
        // Bedtimes 23:00 and 00:00 are 60 min apart (avg deviation 30 min) => ~83%
        assertEquals(83, insights.consistencyPercent)
    }
}
