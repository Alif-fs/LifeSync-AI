package com.example.data.analytics

import com.example.data.remote.ActivityLogDto
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.example.data.sleep.SleepQuality
import com.example.data.sleep.SleepTrackerEngine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Computes descriptive wellness analytics strictly from actual recorded database entries.
 * Never fabricates missing days, never interpolates values, and never computes clinical risk scores.
 */
object AnalyticsEngine {

    private const val DAY_MS = 86_400_000L

    fun startOfDayMillis(timestampMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestampMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun addDays(dayStartMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = dayStartMillis
        cal.add(Calendar.DAY_OF_YEAR, days)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun buildRange(
        preset: AnalyticsRangePreset,
        nowMillis: Long = System.currentTimeMillis(),
        customStartMillis: Long? = null,
        customEndMillis: Long? = null
    ): DateRangeWindow {
        val todayStart = startOfDayMillis(nowMillis)
        return when (preset) {
            AnalyticsRangePreset.DAILY -> DateRangeWindow(
                startDayMillis = todayStart,
                endDayMillis = todayStart,
                endExclusiveMillis = addDays(todayStart, 1),
                dayCount = 1,
                preset = preset
            )
            AnalyticsRangePreset.WEEKLY -> {
                val start = addDays(todayStart, -6)
                DateRangeWindow(
                    startDayMillis = start,
                    endDayMillis = todayStart,
                    endExclusiveMillis = addDays(todayStart, 1),
                    dayCount = 7,
                    preset = preset
                )
            }
            AnalyticsRangePreset.MONTHLY -> {
                val start = addDays(todayStart, -29)
                DateRangeWindow(
                    startDayMillis = start,
                    endDayMillis = todayStart,
                    endExclusiveMillis = addDays(todayStart, 1),
                    dayCount = 30,
                    preset = preset
                )
            }
            AnalyticsRangePreset.CUSTOM -> {
                val rawStart = startOfDayMillis(customStartMillis ?: addDays(todayStart, -6))
                val rawEnd = startOfDayMillis(customEndMillis ?: todayStart)
                val start = minOf(rawStart, rawEnd)
                val end = maxOf(rawStart, rawEnd)
                val days = enumerateDayStarts(start, end).size.coerceAtLeast(1)
                DateRangeWindow(
                    startDayMillis = start,
                    endDayMillis = end,
                    endExclusiveMillis = addDays(end, 1),
                    dayCount = days,
                    preset = preset
                )
            }
        }
    }

    fun buildPreviousRange(range: DateRangeWindow): DateRangeWindow {
        val prevEnd = addDays(range.startDayMillis, -1)
        val prevStart = addDays(range.startDayMillis, -range.dayCount)
        return DateRangeWindow(
            startDayMillis = prevStart,
            endDayMillis = prevEnd,
            endExclusiveMillis = range.startDayMillis,
            dayCount = range.dayCount,
            preset = range.preset
        )
    }

    fun enumerateDayStarts(startDayMillis: Long, endDayMillis: Long): List<Long> {
        val days = mutableListOf<Long>()
        var cursor = startOfDayMillis(startDayMillis)
        val target = startOfDayMillis(endDayMillis)
        var guard = 0
        while (cursor <= target && guard < 366) {
            days.add(cursor)
            cursor = addDays(cursor, 1)
            guard++
        }
        return days
    }

    fun buildSnapshot(
        healthMetrics: List<HealthMetricDto>,
        nutritionLogs: List<NutritionLogDto>,
        activityLogs: List<ActivityLogDto>,
        preset: AnalyticsRangePreset,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        customStartMillis: Long? = null,
        customEndMillis: Long? = null,
        calendarMonthOffset: Int = 0,
        sleepGoalHours: Double = 8.0
    ): AnalyticsReportSnapshot {
        val range = buildRange(preset, nowMillis, customStartMillis, customEndMillis)
        val prevRange = buildPreviousRange(range)
        val dayStarts = enumerateDayStarts(range.startDayMillis, range.endDayMillis)

        val shortFmt = when {
            range.dayCount == 1 -> SimpleDateFormat("d MMM", locale)
            range.dayCount <= 10 -> SimpleDateFormat("EEE", locale)
            else -> SimpleDateFormat("d MMM", locale)
        }
        val fullFmt = SimpleDateFormat("d MMM yyyy", locale)
        val monthFmt = SimpleDateFormat("MMMM yyyy", locale)

        // Filter actual DB records for current & previous ranges (excluding removed HR/SpO2)
        val activeHealth = healthMetrics.filterNot { HealthMetricType.isRemoved(it.metricType) }
        val currHealth = activeHealth.filter { it.inWindow(range) }.sortedByDescending { it.recordedMillis() }
        val prevHealth = activeHealth.filter { it.inWindow(prevRange) }
        val currNutrition = nutritionLogs.filter { it.inWindow(range) }.sortedByDescending { it.recordedMillis() }
        val prevNutrition = nutritionLogs.filter { it.inWindow(prevRange) }
        val currActivity = activityLogs.filter { it.inWindow(range) }.sortedByDescending { it.recordedMillis() }
        val prevActivity = activityLogs.filter { it.inWindow(prevRange) }

        val currMeals = currNutrition.filter { it.mealType != MealType.WATER.name }
        val prevMeals = prevNutrition.filter { it.mealType != MealType.WATER.name }
        val currWater = currNutrition.filter { it.mealType == MealType.WATER.name || (it.waterMl ?: 0.0) > 0.0 }
        val prevWater = prevNutrition.filter { it.mealType == MealType.WATER.name || (it.waterMl ?: 0.0) > 0.0 }

        val currSleep = currHealth.filter { it.metricType == HealthMetricType.SLEEP_HOURS.name }
        val prevSleep = prevHealth.filter { it.metricType == HealthMetricType.SLEEP_HOURS.name }

        // Daily overview always reflects the real "today" calendar day
        val todayStart = startOfDayMillis(nowMillis)
        val todayEnd = addDays(todayStart, 1)
        val todayHealth = activeHealth.filter { it.recordedMillis() in todayStart until todayEnd }
        val todayNutrition = nutritionLogs.filter { it.recordedMillis() in todayStart until todayEnd }
        val todayMeals = todayNutrition.filter { it.mealType != MealType.WATER.name }
        val todayWater = todayNutrition.filter { it.mealType == MealType.WATER.name || (it.waterMl ?: 0.0) > 0.0 }
        val todayActivity = activityLogs.filter { it.recordedMillis() in todayStart until todayEnd }

        val latestBpToday = todayHealth
            .filter { it.metricType == HealthMetricType.BLOOD_PRESSURE.name }
            .maxByOrNull { it.recordedMillis() }

        val dailyOverview = DailyOverviewSummary(
            dayLabel = fullFmt.format(Date(todayStart)),
            latestSleepHours = todayHealth.filter { it.metricType == HealthMetricType.SLEEP_HOURS.name }
                .maxByOrNull { it.recordedMillis() }?.value,
            latestWeightKg = todayHealth.filter { it.metricType == HealthMetricType.WEIGHT_KG.name }
                .maxByOrNull { it.recordedMillis() }?.value,
            latestBpSystolic = latestBpToday?.value,
            latestBpDiastolic = latestBpToday?.secondaryValue,
            totalCaloriesKcal = todayMeals.sumOf { it.calories },
            mealCount = todayMeals.size,
            totalWaterMl = todayNutrition.sumOf { it.waterMl ?: 0.0 },
            waterEntryCount = todayWater.size,
            totalActiveMinutes = todayActivity.sumOf { it.durationMinutes },
            totalSteps = todayActivity.sumOf { it.steps ?: 0 },
            activityCount = todayActivity.size,
            recordedTodayCount = todayHealth.size + todayNutrition.size + todayActivity.size
        )

        // Build daily series with honest null gaps where no records exist
        // For sleepSeries, prefer main-sleep hours if present on a day (so naps don't distort nightly duration chart)
        val safeSleepGoal = sleepGoalHours.coerceIn(5.0, 11.0)
        val sleepByDay = currSleep.groupBy { startOfDayMillis(it.recordedMillis()) }
        val sleepSeries = dayStarts.map { day ->
            val items = sleepByDay[day].orEmpty()
            val parsedItems = items.map { it to SleepTrackerEngine.parseNote(it.note) }
            val mainOnly = parsedItems.filter { !it.second.isNap }
            val effectiveItems = if (mainOnly.isNotEmpty()) mainOnly.map { it.first } else items
            val effectiveHours = if (effectiveItems.isNotEmpty()) effectiveItems.sumOf { it.value } else null
            DailyMetricPoint(
                dayStartMillis = day,
                shortLabel = shortFmt.format(Date(day)),
                fullDateLabel = fullFmt.format(Date(day)),
                value = effectiveHours,
                minValue = effectiveItems.minOfOrNull { it.value },
                maxValue = effectiveItems.maxOfOrNull { it.value },
                recordCount = items.size,
                sources = items.map { it.source }.toSet()
            )
        }
        val sleepAdvanced = computeAdvancedSleep(
            currSleep = currSleep,
            sleepDaysLoggedCount = sleepByDay.size,
            totalDaysInRange = range.dayCount,
            goalHours = safeSleepGoal,
            fullFmt = fullFmt
        )

        val waterByDay = currWater.groupBy { startOfDayMillis(it.recordedMillis()) }
        val hydrationSeries = dayStarts.map { day ->
            val items = waterByDay[day].orEmpty()
            DailyMetricPoint(
                dayStartMillis = day,
                shortLabel = shortFmt.format(Date(day)),
                fullDateLabel = fullFmt.format(Date(day)),
                value = if (items.isNotEmpty()) items.sumOf { it.waterMl ?: 0.0 } else null,
                recordCount = items.size
            )
        }

        val mealsByDay = currMeals.groupBy { startOfDayMillis(it.recordedMillis()) }
        val nutritionSeries = dayStarts.map { day ->
            val items = mealsByDay[day].orEmpty()
            DailyMetricPoint(
                dayStartMillis = day,
                shortLabel = shortFmt.format(Date(day)),
                fullDateLabel = fullFmt.format(Date(day)),
                value = if (items.isNotEmpty()) items.sumOf { it.calories } else null,
                secondaryValue = if (items.isNotEmpty()) items.sumOf { it.proteinGrams ?: 0.0 } else null,
                recordCount = items.size
            )
        }

        val activityByDay = currActivity.groupBy { startOfDayMillis(it.recordedMillis()) }
        val activitySeries = dayStarts.map { day ->
            val items = activityByDay[day].orEmpty()
            DailyMetricPoint(
                dayStartMillis = day,
                shortLabel = shortFmt.format(Date(day)),
                fullDateLabel = fullFmt.format(Date(day)),
                value = if (items.isNotEmpty()) items.sumOf { it.durationMinutes }.toDouble() else null,
                secondaryValue = if (items.isNotEmpty()) items.sumOf { it.steps ?: 0 }.toDouble() else null,
                recordCount = items.size,
                sources = items.map { it.source }.toSet()
            )
        }

        // Descriptive statistics (record-based for sleep, daily-total-based for hydration/nutrition/activity)
        val sleepStats = statsOf(currSleep.map { it.value to it.recordedMillis() })

        val currWaterDayTotals = hydrationSeries.mapNotNull { pt -> pt.value?.let { it to pt.dayStartMillis } }
        val prevWaterDayTotals = prevWater.groupBy { startOfDayMillis(it.recordedMillis()) }
            .values.map { list -> list.sumOf { it.waterMl ?: 0.0 } }
        val hydrationStats = statsOf(currWaterDayTotals)

        val currMealDayTotals = nutritionSeries.mapNotNull { pt -> pt.value?.let { it to pt.dayStartMillis } }
        val prevMealDayTotals = prevMeals.groupBy { startOfDayMillis(it.recordedMillis()) }
            .values.map { list -> list.sumOf { it.calories } }
        val nutritionStats = statsOf(currMealDayTotals)

        val currActDayTotals = activitySeries.mapNotNull { pt -> pt.value?.let { it to pt.dayStartMillis } }
        val prevActDayTotals = prevActivity.groupBy { startOfDayMillis(it.recordedMillis()) }
            .values.map { list -> list.sumOf { it.durationMinutes }.toDouble() }
        val activityStats = statsOf(currActDayTotals)

        // Coverages
        val sleepCoverage = MetricCoverage(sleepByDay.size, range.dayCount, currSleep.size)
        val hydrationCoverage = MetricCoverage(waterByDay.size, range.dayCount, currWater.size)
        val nutritionCoverage = MetricCoverage(mealsByDay.size, range.dayCount, currMeals.size)
        val activityCoverage = MetricCoverage(activityByDay.size, range.dayCount, currActivity.size)

        // Historical period-over-period comparisons
        val sleepComparison = compare(
            currentValues = currSleep.map { it.value },
            previousValues = prevSleep.map { it.value },
            currCount = currSleep.size,
            prevCount = prevSleep.size
        )
        val hydrationComparison = compare(
            currentValues = currWaterDayTotals.map { it.first },
            previousValues = prevWaterDayTotals,
            currCount = currWater.size,
            prevCount = prevWater.size
        )
        val nutritionComparison = compare(
            currentValues = currMealDayTotals.map { it.first },
            previousValues = prevMealDayTotals,
            currCount = currMeals.size,
            prevCount = prevMeals.size
        )
        val activityComparison = compare(
            currentValues = currActDayTotals.map { it.first },
            previousValues = prevActDayTotals,
            currCount = currActivity.size,
            prevCount = prevActivity.size
        )

        // Missing or incomplete data list (honestly flagged)
        val flags = mutableListOf<MissingDataFlag>()
        fun addFlagIfNeeded(key: String, cov: MetricCoverage) {
            if (cov.isMissing || cov.isPartial) {
                flags.add(MissingDataFlag(key, cov.daysWithData, cov.totalDays, cov.isMissing))
            }
        }
        addFlagIfNeeded("SLEEP", sleepCoverage)
        addFlagIfNeeded("HYDRATION", hydrationCoverage)
        addFlagIfNeeded("NUTRITION", nutritionCoverage)
        addFlagIfNeeded("ACTIVITY", activityCoverage)

        // Macro totals (nullable when no meal logs recorded those fields)
        val proteins = currMeals.mapNotNull { it.proteinGrams }
        val carbs = currMeals.mapNotNull { it.carbsGrams }
        val fats = currMeals.mapNotNull { it.fatGrams }
        val fibers = currMeals.mapNotNull { it.fiberGrams }

        // Distinct active days inside the selected range
        val activeDaySet = mutableSetOf<Long>()
        currHealth.forEach { activeDaySet.add(startOfDayMillis(it.recordedMillis())) }
        currNutrition.forEach { activeDaySet.add(startOfDayMillis(it.recordedMillis())) }
        currActivity.forEach { activeDaySet.add(startOfDayMillis(it.recordedMillis())) }

        // Build Monthly Habit Calendar Grid
        val (monthTitle, calendarDays) = buildHabitCalendar(
            healthMetrics = activeHealth,
            nutritionLogs = nutritionLogs,
            activityLogs = activityLogs,
            nowMillis = nowMillis,
            monthOffset = calendarMonthOffset,
            monthFmt = monthFmt,
            fullFmt = fullFmt
        )

        return AnalyticsReportSnapshot(
            range = range,
            previousRange = prevRange,
            calendarMonthTitle = monthTitle,
            dailyOverview = dailyOverview,
            sleepSeries = sleepSeries,
            sleepStats = sleepStats,
            sleepCoverage = sleepCoverage,
            sleepComparison = sleepComparison,
            sleepGoalHours = safeSleepGoal,
            sleepAdvanced = sleepAdvanced,
            hydrationSeries = hydrationSeries,
            hydrationStats = hydrationStats,
            hydrationCoverage = hydrationCoverage,
            hydrationComparison = hydrationComparison,
            nutritionSeries = nutritionSeries,
            nutritionStats = nutritionStats,
            nutritionCoverage = nutritionCoverage,
            nutritionComparison = nutritionComparison,
            nutritionTotalProteinG = if (proteins.isNotEmpty()) proteins.sum() else null,
            nutritionTotalCarbsG = if (carbs.isNotEmpty()) carbs.sum() else null,
            nutritionTotalFatG = if (fats.isNotEmpty()) fats.sum() else null,
            nutritionTotalFiberG = if (fibers.isNotEmpty()) fibers.sum() else null,
            activitySeries = activitySeries,
            activityStats = activityStats,
            activityCoverage = activityCoverage,
            activityComparison = activityComparison,
            activityTotalSteps = currActivity.sumOf { it.steps ?: 0 },
            activityTotalDistanceKm = currActivity.sumOf { it.distanceKm ?: 0.0 },
            habitCalendarDays = calendarDays,
            activityHistory = currActivity,
            hydrationHistory = currWater,
            nutritionHistory = currMeals,
            healthMetricsInRange = currHealth,
            missingOrIncompleteFlags = flags,
            totalRecordsInRange = currHealth.size + currNutrition.size + currActivity.size,
            totalRecordsInPreviousRange = prevHealth.size + prevNutrition.size + prevActivity.size,
            activeDaysInRange = activeDaySet.size
        )
    }

    private fun buildHabitCalendar(
        healthMetrics: List<HealthMetricDto>,
        nutritionLogs: List<NutritionLogDto>,
        activityLogs: List<ActivityLogDto>,
        nowMillis: Long,
        monthOffset: Int,
        monthFmt: SimpleDateFormat,
        fullFmt: SimpleDateFormat
    ): Pair<String, List<HabitDaySummary>> {
        val todayStart = startOfDayMillis(nowMillis)
        val cal = Calendar.getInstance()
        cal.timeInMillis = todayStart
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, monthOffset)

        val targetMonth = cal.get(Calendar.MONTH)
        val targetYear = cal.get(Calendar.YEAR)
        val title = monthFmt.format(cal.time)

        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun .. 7=Sat
        val leadingEmptyDays = (firstDayOfWeek - Calendar.SUNDAY + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = ((leadingEmptyDays + daysInMonth + 6) / 7) * 7

        val gridStart = addDays(cal.timeInMillis, -leadingEmptyDays)

        val healthByDay = healthMetrics.groupBy { startOfDayMillis(it.recordedMillis()) }
        val nutritionByDay = nutritionLogs.groupBy { startOfDayMillis(it.recordedMillis()) }
        val activityByDay = activityLogs.groupBy { startOfDayMillis(it.recordedMillis()) }

        val days = (0 until totalCells).map { offset ->
            val dayStart = addDays(gridStart, offset)
            val dCal = Calendar.getInstance().apply { timeInMillis = dayStart }
            val inMonth = dCal.get(Calendar.MONTH) == targetMonth && dCal.get(Calendar.YEAR) == targetYear

            val hItems = healthByDay[dayStart].orEmpty()
            val nItems = nutritionByDay[dayStart].orEmpty()
            val aItems = activityByDay[dayStart].orEmpty()

            HabitDaySummary(
                dayStartMillis = dayStart,
                dayOfMonth = dCal.get(Calendar.DAY_OF_MONTH),
                fullDateLabel = fullFmt.format(Date(dayStart)),
                hasSleep = hItems.any { it.metricType == HealthMetricType.SLEEP_HOURS.name },
                hasHydration = nItems.any { it.mealType == MealType.WATER.name || (it.waterMl ?: 0.0) > 0.0 },
                hasNutrition = nItems.any { it.mealType != MealType.WATER.name },
                hasActivity = aItems.isNotEmpty(),
                totalEntries = hItems.size + nItems.size + aItems.size,
                isInCurrentMonth = inMonth,
                isToday = dayStart == todayStart,
                isFuture = dayStart > todayStart
            )
        }
        return title to days
    }

    private fun statsOf(entries: List<Pair<Double, Long>>): MetricStats {
        if (entries.isEmpty()) {
            return MetricStats(0, 0.0, null, null, null, null, null)
        }
        val values = entries.map { it.first }
        val latest = entries.maxByOrNull { it.second }
        return MetricStats(
            count = entries.size,
            sum = values.sum(),
            average = values.average(),
            min = values.minOrNull(),
            max = values.maxOrNull(),
            latestValue = latest?.first,
            latestTimestampMillis = latest?.second
        )
    }

    private fun compare(
        currentValues: List<Double>,
        previousValues: List<Double>,
        currCount: Int,
        prevCount: Int
    ): MetricComparison {
        val currAvg = if (currentValues.isNotEmpty()) currentValues.average() else null
        val prevAvg = if (previousValues.isNotEmpty()) previousValues.average() else null
        val deltaAbs = if (currAvg != null && prevAvg != null) currAvg - prevAvg else null
        val deltaPct = if (currAvg != null && prevAvg != null && prevAvg != 0.0) {
            ((currAvg - prevAvg) / prevAvg) * 100.0
        } else {
            null
        }
        return MetricComparison(
            currentAverage = currAvg,
            previousAverage = prevAvg,
            deltaAbsolute = deltaAbs,
            deltaPercent = deltaPct,
            currentRecordCount = currCount,
            previousRecordCount = prevCount
        )
    }

    private fun computeAdvancedSleep(
        currSleep: List<HealthMetricDto>,
        sleepDaysLoggedCount: Int,
        totalDaysInRange: Int,
        goalHours: Double,
        fullFmt: SimpleDateFormat
    ): AdvancedSleepStatistics {
        val nights = currSleep.map { dto ->
            val details = SleepTrackerEngine.parseNote(dto.note)
            val recorded = dto.recordedMillis()
            val dayStart = startOfDayMillis(recorded)
            SleepNightSummary(
                id = dto.id,
                dayStartMillis = dayStart,
                dateLabel = fullFmt.format(Date(recorded)),
                durationHours = dto.value,
                bedTimeMinutes = details.bedTimeMinutes,
                wakeTimeMinutes = details.wakeTimeMinutes,
                quality = details.quality,
                wakeUpsCount = details.wakeUpsCount,
                isNap = details.isNap,
                userNote = details.userNote,
                metGoal = !details.isNap && dto.value >= (goalHours - 0.5)
            )
        }.sortedByDescending { it.dayStartMillis }

        val mainNights = nights.filter { !it.isNap }
        val naps = nights.filter { it.isNap }

        val avgHours = if (mainNights.isNotEmpty()) mainNights.map { it.durationHours }.average() else null
        val totalBalance = if (mainNights.isNotEmpty()) mainNights.sumOf { it.durationHours - goalHours } else null
        val avgDelta = avgHours?.let { it - goalHours }
        val shortest = mainNights.minByOrNull { it.durationHours }
        val longest = mainNights.maxByOrNull { it.durationHours }

        val avgBed = circularAverageMinutes(mainNights.mapNotNull { it.bedTimeMinutes })
        val avgWake = circularAverageMinutes(mainNights.mapNotNull { it.wakeTimeMinutes })
        val consistency = computeBedtimeConsistency(mainNights.mapNotNull { it.bedTimeMinutes })

        val rated = mainNights.mapNotNull { it.quality }
        val avgQuality = if (rated.isNotEmpty()) rated.map { it.rating.toDouble() }.average() else null
        val distribution = SleepQuality.entries.reversed().map { q ->
            SleepQualityBucket(
                quality = q,
                count = rated.count { it == q }
            )
        }

        val missingDays = (totalDaysInRange - sleepDaysLoggedCount).coerceAtLeast(0)

        return AdvancedSleepStatistics(
            goalHours = goalHours,
            mainNightsCount = mainNights.size,
            daysLoggedCount = sleepDaysLoggedCount,
            totalDaysInRange = totalDaysInRange,
            missingDaysCount = missingDays,
            onTargetNights = mainNights.count { it.metGoal },
            averageHours = avgHours,
            totalBalanceHours = totalBalance,
            averageDeltaVsGoalHours = avgDelta,
            shortestNight = shortest,
            longestNight = longest,
            avgBedTimeMinutes = avgBed,
            avgWakeTimeMinutes = avgWake,
            consistencyPercent = consistency,
            averageQuality = avgQuality,
            ratedNightsCount = rated.size,
            qualityDistribution = distribution,
            totalWakeUps = mainNights.sumOf { it.wakeUpsCount },
            napCount = naps.size,
            totalNapHours = naps.sumOf { it.durationHours },
            nights = nights
        )
    }

    private fun circularAverageMinutes(minutesList: List<Int>): Int? {
        if (minutesList.isEmpty()) return null
        val minutesPerDay = 1440.0
        var sinSum = 0.0
        var cosSum = 0.0
        minutesList.forEach { m ->
            val wrapped = ((m % 1440) + 1440) % 1440
            val angle = (wrapped / minutesPerDay) * 2.0 * PI
            sinSum += sin(angle)
            cosSum += cos(angle)
        }
        val avgAngle = atan2(sinSum / minutesList.size, cosSum / minutesList.size)
        val normalized = if (avgAngle < 0.0) avgAngle + 2.0 * PI else avgAngle
        return ((normalized / (2.0 * PI)) * minutesPerDay).roundToInt() % 1440
    }

    private fun computeBedtimeConsistency(bedMinutes: List<Int>): Int? {
        if (bedMinutes.size < 2) return null
        val shifted = bedMinutes.map { ((it - 18 * 60) + 1440) % 1440 }
        val avg = shifted.average()
        val avgDeviationMin = shifted.map { abs(it - avg) }.average()
        return (100.0 - (avgDeviationMin / 1.8)).roundToInt().coerceIn(0, 100)
    }

    fun formatCompact(value: Double, decimals: Int = 1): String {
        return if (decimals <= 0) {
            value.roundToInt().toString()
        } else {
            val rounded = (value * 10.0).roundToInt() / 10.0
            if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
        }
    }

    private fun HealthMetricDto.inWindow(w: DateRangeWindow): Boolean {
        val ms = recordedMillis()
        return ms in w.startDayMillis until w.endExclusiveMillis
    }

    private fun NutritionLogDto.inWindow(w: DateRangeWindow): Boolean {
        val ms = recordedMillis()
        return ms in w.startDayMillis until w.endExclusiveMillis
    }

    private fun ActivityLogDto.inWindow(w: DateRangeWindow): Boolean {
        val ms = recordedMillis()
        return ms in w.startDayMillis until w.endExclusiveMillis
    }

    private fun HealthMetricDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun NutritionLogDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun ActivityLogDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L
}
