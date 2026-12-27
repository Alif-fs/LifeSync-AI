package com.example.data.sleep

import com.example.data.analytics.AnalyticsEngine
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SleepQuality(val rating: Int) {
    POOR(1),
    FAIR(2),
    GOOD(3),
    RESTFUL(4),
    GREAT(5);

    companion object {
        fun fromRating(rating: Int?): SleepQuality? =
            entries.firstOrNull { it.rating == rating }
    }
}

data class SleepEntryDetails(
    val bedTimeMinutes: Int? = null,
    val wakeTimeMinutes: Int? = null,
    val quality: SleepQuality? = null,
    val wakeUpsCount: Int = 0,
    val isNap: Boolean = false,
    val userNote: String? = null
)

data class ParsedSleepEntry(
    val dto: HealthMetricDto,
    val durationHours: Double,
    val recordedAtMillis: Long,
    val details: SleepEntryDetails
)

data class SleepDayBar(
    val dayStartMillis: Long,
    val shortLabel: String,
    val hours: Double?,
    val quality: SleepQuality?,
    val isToday: Boolean,
    val metGoal: Boolean
)

data class SleepInsightsSnapshot(
    val goalHours: Double,
    val latestEntry: ParsedSleepEntry?,
    val nightsLogged7d: Int,
    val onTargetNights7d: Int,
    val averageHours7d: Double?,
    val averageQuality7d: Double?,
    val balanceHours7d: Double?,
    val consistencyPercent: Int?,
    val last7Days: List<SleepDayBar>,
    val recentEntries: List<ParsedSleepEntry>
)

/**
 * Pure sleep calculation, metadata codec, and 7-day insights engine.
 * Encodes optional bedtime, wake time, quality, wake-ups, and nap metadata cleanly inside
 * HealthMetricDto.note so no destructive Room schema migration is required and cloud backup/sync
 * automatically preserves every detail.
 */
object SleepTrackerEngine {

    private const val META_PREFIX = "[SL|"
    private const val META_SUFFIX = "]"
    private const val MINUTES_PER_DAY = 24 * 60
    private const val MAX_NOTE_LENGTH = 200

    fun formatMinutesOfDay(minutesOfDay: Int): String {
        val wrapped = ((minutesOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val h = wrapped / 60
        val m = wrapped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatDisplayTime(minutesOfDay: Int): String {
        val wrapped = ((minutesOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val h24 = wrapped / 60
        val m = wrapped % 60
        val suffix = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
    }

    fun formatHoursMinutes(hours: Double): String {
        val totalMinutes = (hours.coerceAtLeast(0.0) * 60.0).roundToInt()
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }

    fun computeDurationHours(bedMinutes: Int, wakeMinutes: Int): Double {
        var diff = wakeMinutes - bedMinutes
        if (diff <= 0) diff += MINUTES_PER_DAY
        return ((diff / 60.0) * 100.0).roundToInt() / 100.0
    }

    fun minutesOfDayFromMillis(timestampMillis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun encodeNote(details: SleepEntryDetails): String? {
        val tokens = mutableListOf<String>()
        details.bedTimeMinutes?.let { tokens.add("bed=${formatMinutesOfDay(it)}") }
        details.wakeTimeMinutes?.let { tokens.add("wake=${formatMinutesOfDay(it)}") }
        details.quality?.let { tokens.add("q=${it.rating}") }
        if (details.wakeUpsCount > 0) tokens.add("w=${details.wakeUpsCount.coerceAtMost(20)}")
        if (details.isNap) tokens.add("nap=1")

        val cleanUser = details.userNote?.trim()?.takeIf { it.isNotEmpty() }
        if (tokens.isEmpty()) return cleanUser?.take(MAX_NOTE_LENGTH)

        val header = "$META_PREFIX${tokens.joinToString("|")}$META_SUFFIX"
        if (cleanUser == null) return header.take(MAX_NOTE_LENGTH)

        val remaining = (MAX_NOTE_LENGTH - header.length - 1).coerceAtLeast(0)
        return if (remaining == 0) {
            header.take(MAX_NOTE_LENGTH)
        } else {
            "$header ${cleanUser.take(remaining)}"
        }
    }

    fun parseNote(rawNote: String?): SleepEntryDetails {
        if (rawNote.isNullOrBlank()) return SleepEntryDetails()
        val trimmed = rawNote.trim()
        if (!trimmed.startsWith(META_PREFIX)) {
            return SleepEntryDetails(userNote = trimmed)
        }
        val endIdx = trimmed.indexOf(META_SUFFIX)
        if (endIdx <= META_PREFIX.length) {
            return SleepEntryDetails(userNote = trimmed)
        }
        val metaBody = trimmed.substring(META_PREFIX.length, endIdx)
        val remainder = trimmed.substring(endIdx + 1).trim().takeIf { it.isNotEmpty() }

        var bedMin: Int? = null
        var wakeMin: Int? = null
        var quality: SleepQuality? = null
        var wakeUps = 0
        var isNap = false

        metaBody.split("|").forEach { token ->
            val eq = token.indexOf('=')
            if (eq <= 0) return@forEach
            val key = token.substring(0, eq)
            val value = token.substring(eq + 1)
            when (key) {
                "bed" -> bedMin = parseHhMm(value)
                "wake" -> wakeMin = parseHhMm(value)
                "q" -> quality = SleepQuality.fromRating(value.toIntOrNull())
                "w" -> wakeUps = value.toIntOrNull()?.coerceIn(0, 20) ?: 0
                "nap" -> isNap = value == "1"
            }
        }

        return SleepEntryDetails(
            bedTimeMinutes = bedMin,
            wakeTimeMinutes = wakeMin,
            quality = quality,
            wakeUpsCount = wakeUps,
            isNap = isNap,
            userNote = remainder
        )
    }

    private fun parseHhMm(value: String): Int? {
        val parts = value.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun buildInsights(
        healthMetrics: List<HealthMetricDto>,
        goalHours: Double = 8.0,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): SleepInsightsSnapshot {
        val sleepEntries = healthMetrics
            .filter { it.metricType == HealthMetricType.SLEEP_HOURS.name }
            .map { dto ->
                ParsedSleepEntry(
                    dto = dto,
                    durationHours = dto.value,
                    recordedAtMillis = dto.createdAt?.toDate()?.time ?: dto.updatedAt?.toDate()?.time ?: 0L,
                    details = parseNote(dto.note)
                )
            }
            .sortedByDescending { it.recordedAtMillis }

        val todayStart = AnalyticsEngine.startOfDayMillis(nowMillis)
        val weekStart = AnalyticsEngine.addDays(todayStart, -6)
        val dayFmt = SimpleDateFormat("EEE", locale)

        val entriesByDay = sleepEntries.groupBy { AnalyticsEngine.startOfDayMillis(it.recordedAtMillis) }
        val mainSleep7d = sleepEntries.filter {
            it.recordedAtMillis >= weekStart && !it.details.isNap
        }

        val last7Days = (6 downTo 0).map { daysAgo ->
            val day = AnalyticsEngine.addDays(todayStart, -daysAgo)
            val dayEntries = entriesByDay[day].orEmpty()
            val totalDayHours = if (dayEntries.isNotEmpty()) dayEntries.sumOf { it.durationHours } else null
            val primaryQuality = dayEntries.firstOrNull { it.details.quality != null }?.details?.quality
            SleepDayBar(
                dayStartMillis = day,
                shortLabel = dayFmt.format(Date(day)),
                hours = totalDayHours,
                quality = primaryQuality,
                isToday = day == todayStart,
                metGoal = totalDayHours != null && totalDayHours >= (goalHours - 0.5)
            )
        }

        val loggedBars = last7Days.filter { it.hours != null }
        val nightsLogged7d = loggedBars.size
        val onTargetNights7d = loggedBars.count { it.metGoal }
        val avgHours7d = if (loggedBars.isNotEmpty()) loggedBars.mapNotNull { it.hours }.average() else null
        val balanceHours7d = if (loggedBars.isNotEmpty()) {
            loggedBars.sumOf { (it.hours ?: 0.0) - goalHours }
        } else null

        val qualities = mainSleep7d.mapNotNull { it.details.quality?.rating?.toDouble() }
        val avgQuality = if (qualities.isNotEmpty()) qualities.average() else null

        val consistencyPct = computeBedtimeConsistencyPercent(
            mainSleep7d.mapNotNull { it.details.bedTimeMinutes }
        )

        return SleepInsightsSnapshot(
            goalHours = goalHours,
            latestEntry = sleepEntries.firstOrNull(),
            nightsLogged7d = nightsLogged7d,
            onTargetNights7d = onTargetNights7d,
            averageHours7d = avgHours7d,
            averageQuality7d = avgQuality,
            balanceHours7d = balanceHours7d,
            consistencyPercent = consistencyPct,
            last7Days = last7Days,
            recentEntries = sleepEntries
        )
    }

    /**
     * Converts bedtime spread around circular midnight (e.g. 23:30 vs 00:15 = 45 min apart)
     * into a friendly consistency percentage. Returns null if fewer than 2 bedtimes are logged.
     */
    private fun computeBedtimeConsistencyPercent(bedMinutes: List<Int>): Int? {
        if (bedMinutes.size < 2) return null
        // Shift bedtimes relative to 18:00 so late-night/early-morning times cluster naturally
        val shifted = bedMinutes.map { ((it - 18 * 60) + MINUTES_PER_DAY) % MINUTES_PER_DAY }
        val avg = shifted.average()
        val avgDeviationMin = shifted.map { abs(it - avg) }.average()
        // 0 min deviation => 100%, 180+ min deviation => 0%
        return (100.0 - (avgDeviationMin / 1.8)).roundToInt().coerceIn(0, 100)
    }
}
