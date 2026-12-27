package com.example.data.streak

data class NoFapStreakSnapshot(
    val isActive: Boolean = false,
    val startMillis: Long = 0L,
    val elapsedDays: Int = 0,
    val elapsedHours: Int = 0,
    val elapsedMinutes: Int = 0,
    val bestDays: Int = 0,
    val resetCount: Int = 0,
    val nextMilestoneDays: Int? = NoFapStreakEngine.MILESTONES.first(),
    val daysToNextMilestone: Int = NoFapStreakEngine.MILESTONES.first(),
    val milestoneProgress: Float = 0f,
    val unlockedMilestones: List<Int> = emptyList()
)

/**
 * Pure, deterministic, on-device personal self-control streak calculator.
 * Never invents progress and keeps all tracking private locally.
 */
object NoFapStreakEngine {
    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 60L * MINUTE_MS
    private const val DAY_MS = 24L * HOUR_MS

    val MILESTONES: List<Int> = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)

    fun compute(
        startMillis: Long,
        storedBestDays: Int,
        resetCount: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): NoFapStreakSnapshot {
        val safeBest = storedBestDays.coerceAtLeast(0)
        val safeResets = resetCount.coerceAtLeast(0)

        if (startMillis <= 0L) {
            return NoFapStreakSnapshot(
                isActive = false,
                startMillis = 0L,
                bestDays = safeBest,
                resetCount = safeResets,
                nextMilestoneDays = MILESTONES.first(),
                daysToNextMilestone = MILESTONES.first(),
                milestoneProgress = 0f,
                unlockedMilestones = MILESTONES.filter { safeBest >= it }
            )
        }

        val elapsedMs = (nowMillis - startMillis).coerceAtLeast(0L)
        val totalDays = (elapsedMs / DAY_MS).toInt()
        val remAfterDays = elapsedMs % DAY_MS
        val hours = (remAfterDays / HOUR_MS).toInt()
        val minutes = ((remAfterDays % HOUR_MS) / MINUTE_MS).toInt()

        val effectiveBest = maxOf(safeBest, totalDays)
        val unlocked = MILESTONES.filter { effectiveBest >= it }
        val next = MILESTONES.firstOrNull { it > totalDays }
        val prev = MILESTONES.lastOrNull { it <= totalDays } ?: 0

        val progress = if (next == null) {
            1f
        } else {
            val span = (next - prev).coerceAtLeast(1)
            val fractionalDays = totalDays.toFloat() + (hours.toFloat() / 24f)
            ((fractionalDays - prev) / span.toFloat()).coerceIn(0f, 1f)
        }

        return NoFapStreakSnapshot(
            isActive = true,
            startMillis = startMillis,
            elapsedDays = totalDays,
            elapsedHours = hours,
            elapsedMinutes = minutes,
            bestDays = effectiveBest,
            resetCount = safeResets,
            nextMilestoneDays = next,
            daysToNextMilestone = next?.let { (it - totalDays).coerceAtLeast(0) } ?: 0,
            milestoneProgress = progress,
            unlockedMilestones = unlocked
        )
    }
}
