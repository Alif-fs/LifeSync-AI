package com.example

import com.example.data.analytics.AnalyticsEngine
import com.example.data.analytics.AnalyticsRangePreset
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.sleep.SleepEntryDetails
import com.example.data.sleep.SleepQuality
import com.example.data.sleep.SleepTrackerEngine
import com.example.data.streak.NoFapStreakEngine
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
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SleepStatsAndNoFapTest {

    private fun sleepMetric(
        id: String,
        hours: Double,
        timestampMillis: Long,
        details: SleepEntryDetails
    ): HealthMetricDto = HealthMetricDto(
        id = id,
        userId = "u1",
        metricType = HealthMetricType.SLEEP_HOURS.name,
        value = hours,
        unit = "h",
        note = SleepTrackerEngine.encodeNote(details),
        createdAt = Timestamp(Date(timestampMillis))
    )

    @Test
    fun advancedSleepStats_computesGoalBalanceQualityConsistencyAndSeparatesNaps() {
        val now = AnalyticsEngine.startOfDayMillis(1_735_000_000_000L) + 12 * 3_600_000L
        val d0 = now
        val d1 = AnalyticsEngine.addDays(now, -1) + 9 * 3_600_000L
        val d2 = AnalyticsEngine.addDays(now, -2) + 9 * 3_600_000L
        val napDay = AnalyticsEngine.addDays(now, -1) + 15 * 3_600_000L

        val logs = listOf(
            sleepMetric(
                id = "s1",
                hours = 8.0,
                timestampMillis = d0,
                details = SleepEntryDetails(
                    bedTimeMinutes = 23 * 60 + 30, // 11:30 PM
                    wakeTimeMinutes = 7 * 60 + 30, // 7:30 AM
                    quality = SleepQuality.GREAT,
                    wakeUpsCount = 0
                )
            ),
            sleepMetric(
                id = "s2",
                hours = 7.0,
                timestampMillis = d1,
                details = SleepEntryDetails(
                    bedTimeMinutes = 0 * 60 + 15, // 12:15 AM (only 45 min after 11:30 PM across midnight!)
                    wakeTimeMinutes = 7 * 60 + 15,
                    quality = SleepQuality.GOOD,
                    wakeUpsCount = 2
                )
            ),
            sleepMetric(
                id = "s3",
                hours = 6.0,
                timestampMillis = d2,
                details = SleepEntryDetails(
                    bedTimeMinutes = 23 * 60 + 45, // 11:45 PM
                    wakeTimeMinutes = 5 * 60 + 45,
                    quality = SleepQuality.FAIR,
                    wakeUpsCount = 1
                )
            ),
            sleepMetric(
                id = "nap1",
                hours = 1.0,
                timestampMillis = napDay,
                details = SleepEntryDetails(
                    quality = SleepQuality.RESTFUL,
                    isNap = true
                )
            )
        )

        val snapshot = AnalyticsEngine.buildSnapshot(
            healthMetrics = logs,
            nutritionLogs = emptyList(),
            activityLogs = emptyList(),
            preset = AnalyticsRangePreset.WEEKLY,
            locale = Locale.ENGLISH,
            nowMillis = now,
            sleepGoalHours = 8.0
        )

        val adv = snapshot.sleepAdvanced
        assertEquals(3, adv.mainNightsCount)
        assertEquals(1, adv.napCount)
        assertEquals(1.0, adv.totalNapHours, 0.001)
        assertEquals(3, adv.daysLoggedCount)
        assertEquals(4, adv.missingDaysCount)
        assertEquals(1, adv.onTargetNights) // Only 8.0 meets >= 7.5 goal threshold
        assertEquals(7.0, adv.averageHours ?: 0.0, 0.001)
        assertEquals(-3.0, adv.totalBalanceHours ?: 0.0, 0.001)
        assertEquals("s3", adv.shortestNight?.id)
        assertEquals("s1", adv.longestNight?.id)
        assertEquals(3, adv.totalWakeUps)
        assertEquals(3, adv.ratedNightsCount)
        assertEquals(3.33, adv.averageQuality ?: 0.0, 0.05)

        // Circular average bedtime of 23:30, 00:15, 23:45 should be ~23:50 (1430 min), NOT noon!
        val avgBed = adv.avgBedTimeMinutes
        assertNotNull(avgBed)
        val distFrom2350 = minOf(abs(avgBed!! - 1430), 1440 - abs(avgBed - 1430))
        assertTrue("Expected avgBed near 23:50, got $avgBed", distFrom2350 <= 5)

        // Consistency should be high since bedtimes are within 45 min across midnight
        assertNotNull(adv.consistencyPercent)
        assertTrue(adv.consistencyPercent!! >= 80)

        // Quality distribution excludes the nap
        val greatCount = adv.qualityDistribution.first { it.quality == SleepQuality.GREAT }.count
        val restfulCount = adv.qualityDistribution.first { it.quality == SleepQuality.RESTFUL }.count
        assertEquals(1, greatCount)
        assertEquals(0, restfulCount)
    }

    @Test
    fun advancedSleepStats_emptyLogsRemainHonest() {
        val snapshot = AnalyticsEngine.buildSnapshot(
            healthMetrics = emptyList(),
            nutritionLogs = emptyList(),
            activityLogs = emptyList(),
            preset = AnalyticsRangePreset.WEEKLY,
            locale = Locale.ENGLISH,
            nowMillis = 1_735_000_000_000L,
            sleepGoalHours = 7.5
        )
        val adv = snapshot.sleepAdvanced
        assertEquals(0, adv.mainNightsCount)
        assertEquals(7, adv.missingDaysCount)
        assertNull(adv.averageHours)
        assertNull(adv.totalBalanceHours)
        assertNull(adv.avgBedTimeMinutes)
        assertNull(adv.consistencyPercent)
        assertNull(adv.averageQuality)
        assertTrue(adv.nights.isEmpty())
    }

    @Test
    fun noFapStreakEngine_handlesInactiveActiveAndBestRetention() {
        val idle = NoFapStreakEngine.compute(
            startMillis = 0L,
            storedBestDays = 10,
            resetCount = 2,
            nowMillis = 1_000_000_000L
        )
        assertFalse(idle.isActive)
        assertEquals(10, idle.bestDays)
        assertEquals(2, idle.resetCount)
        assertEquals(listOf(1, 3, 7), idle.unlockedMilestones)

        val dayMs = 86_400_000L
        val hourMs = 3_600_000L
        val minMs = 60_000L
        val start = 1_000_000_000L
        val now = start + (8L * dayMs) + (5L * hourMs) + (42L * minMs)

        val active = NoFapStreakEngine.compute(
            startMillis = start,
            storedBestDays = 4,
            resetCount = 1,
            nowMillis = now
        )
        assertTrue(active.isActive)
        assertEquals(8, active.elapsedDays)
        assertEquals(5, active.elapsedHours)
        assertEquals(42, active.elapsedMinutes)
        assertEquals(8, active.bestDays)
        assertEquals(14, active.nextMilestoneDays)
        assertEquals(6, active.daysToNextMilestone)
        assertEquals(listOf(1, 3, 7), active.unlockedMilestones)
        assertTrue(active.milestoneProgress in 0.1f..0.3f)
    }
}
