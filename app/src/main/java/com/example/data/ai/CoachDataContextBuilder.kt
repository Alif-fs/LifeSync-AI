package com.example.data.ai

import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.HealthConnectMetricSnapshot
import com.example.data.healthconnect.MetricReadState
import com.example.data.healthconnect.UnifiedHealthRecord
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.DataSource
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Aggregates ONLY authorized and available wellness metrics into a privacy-redacted JSON payload.
 * Never includes user display name, email, Firebase UID, device IDs, or free-text personal notes.
 */
object CoachDataContextBuilder {

    private val DAY_MS = TimeUnit.DAYS.toMillis(1)
    private val WEEK_MS = TimeUnit.DAYS.toMillis(7)
    private val MONTH_MS = TimeUnit.DAYS.toMillis(30)

    fun build(
        healthMetrics: List<HealthMetricDto>,
        nutritionLogs: List<NutritionLogDto>,
        activityLogs: List<ActivityLogDto>,
        includeHealthConnect: Boolean,
        healthConnectAvailability: HealthConnectAvailability,
        healthConnectGrantedPermissions: Set<String>,
        healthConnectSnapshots: Map<HealthConnectMetric, HealthConnectMetricSnapshot>,
        healthConnectRecords: List<UnifiedHealthRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): CoachDataScope {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val dailyCutoff = nowMillis - DAY_MS
        val weeklyCutoff = nowMillis - WEEK_MS
        val monthlyCutoff = nowMillis - MONTH_MS

        val allowedHcRecords = if (
            includeHealthConnect && healthConnectAvailability == HealthConnectAvailability.AVAILABLE
        ) {
            healthConnectRecords.filter { rec ->
                val metric = metricForRecordType(rec.metricType)
                metric == null || healthConnectGrantedPermissions.contains(metric.permissionName)
            }
        } else {
            emptyList()
        }

        val dailySummary = summarizeWindow(
            healthMetrics = healthMetrics.filter { it.recordedMillis() >= dailyCutoff },
            nutritionLogs = nutritionLogs.filter { it.recordedMillis() >= dailyCutoff },
            activityLogs = activityLogs.filter { it.recordedMillis() >= dailyCutoff },
            hcRecords = allowedHcRecords.filter { it.timestampMillis >= dailyCutoff },
            dateFormat = dateFormat
        )
        val weeklySummary = summarizeWindow(
            healthMetrics = healthMetrics.filter { it.recordedMillis() >= weeklyCutoff },
            nutritionLogs = nutritionLogs.filter { it.recordedMillis() >= weeklyCutoff },
            activityLogs = activityLogs.filter { it.recordedMillis() >= weeklyCutoff },
            hcRecords = allowedHcRecords.filter { it.timestampMillis >= weeklyCutoff },
            dateFormat = dateFormat
        )
        val monthlySummary = summarizeWindow(
            healthMetrics = healthMetrics.filter { it.recordedMillis() >= monthlyCutoff },
            nutritionLogs = nutritionLogs.filter { it.recordedMillis() >= monthlyCutoff },
            activityLogs = activityLogs.filter { it.recordedMillis() >= monthlyCutoff },
            hcRecords = allowedHcRecords.filter { it.timestampMillis >= monthlyCutoff },
            dateFormat = dateFormat
        )

        val hasWearOs = healthMetrics.any { it.source == DataSource.WEAR_OS.name } ||
            activityLogs.any { it.source == DataSource.WEAR_OS.name }

        val authorizedHcCount = if (includeHealthConnect) {
            HealthConnectMetric.entries.count { healthConnectGrantedPermissions.contains(it.permissionName) }
        } else {
            0
        }

        val missingCategories = mutableListOf<String>()
        if (monthlySummary.sleepCount == 0 && allowedHcRecords.none { it.metricType == HealthConnectMetric.SLEEP_SESSIONS.name }) {
            missingCategories.add("SLEEP_LOGS")
        }
        if (monthlySummary.mealCount == 0) {
            missingCategories.add("NUTRITION_MEAL_LOGS")
        }
        if (monthlySummary.waterEntryCount == 0) {
            missingCategories.add("HYDRATION_LOGS")
        }
        if (monthlySummary.activityCount == 0 && allowedHcRecords.none { it.metricType == HealthConnectMetric.EXERCISE_SESSIONS.name || it.metricType == HealthConnectMetric.STEPS.name }) {
            missingCategories.add("ACTIVITY_AND_STEPS_LOGS")
        }

        val root = JSONObject().apply {
            put("generatedForDate", dateFormat.format(Date(nowMillis)))
            put("privacyMode", "AGGREGATED_NO_PII")
            put("healthConnectIncludedByUser", includeHealthConnect)
            put("healthConnectAvailability", healthConnectAvailability.name)
            put("windows", JSONObject().apply {
                put("daily_last_24h", dailySummary.json)
                put("weekly_last_7d", weeklySummary.json)
                put("monthly_last_30d", monthlySummary.json)
            })
            put("healthConnectAuthorizedLatest", JSONObject().apply {
                HealthConnectMetric.entries.forEach { metric ->
                    val granted = healthConnectGrantedPermissions.contains(metric.permissionName)
                    val snap = healthConnectSnapshots[metric]
                    when {
                        !includeHealthConnect -> put(metric.name, "EXCLUDED_BY_USER_PRIVACY_SETTING")
                        healthConnectAvailability != HealthConnectAvailability.AVAILABLE -> put(metric.name, "UNAVAILABLE_ON_DEVICE")
                        !granted -> put(metric.name, "UNAUTHORIZED_NOT_ACCESSED")
                        snap?.state == MetricReadState.AVAILABLE && !snap.latestValueFormatted.isNullOrBlank() -> {
                            put(
                                metric.name,
                                JSONObject().apply {
                                    put("latestValue", "${snap.latestValueFormatted} ${snap.unit}")
                                    put("recordCount30d", snap.recordCount)
                                    put("source", "HEALTH_CONNECT")
                                    snap.timestampMillis?.let {
                                        put("latestDate", dateFormat.format(Date(it)))
                                    }
                                }
                            )
                        }
                        else -> put(metric.name, "NO_RECORDS_30D")
                    }
                }
            })
            put("missingOrEmptyCategories", JSONArray(missingCategories))
        }

        val hasAnyData = monthlySummary.totalRecords > 0 ||
            (includeHealthConnect && healthConnectSnapshots.values.any {
                it.state == MetricReadState.AVAILABLE && it.recordCount > 0
            })

        return CoachDataScope(
            dailyRecordCount = dailySummary.totalRecords,
            weeklyRecordCount = weeklySummary.totalRecords,
            monthlyRecordCount = monthlySummary.totalRecords,
            authorizedHealthConnectTypes = authorizedHcCount,
            totalHealthConnectTypes = HealthConnectMetric.entries.size,
            includesHealthConnect = includeHealthConnect && authorizedHcCount > 0,
            includesWearOsRecords = hasWearOs,
            hasAnyRecordedData = hasAnyData,
            missingCategories = missingCategories,
            contextJson = root.toString()
        )
    }

    private data class WindowSummary(
        val totalRecords: Int,
        val sleepCount: Int,
        val mealCount: Int,
        val waterEntryCount: Int,
        val activityCount: Int,
        val json: JSONObject
    )

    private fun summarizeWindow(
        healthMetrics: List<HealthMetricDto>,
        nutritionLogs: List<NutritionLogDto>,
        activityLogs: List<ActivityLogDto>,
        hcRecords: List<UnifiedHealthRecord>,
        dateFormat: SimpleDateFormat
    ): WindowSummary {
        val activeMetrics = healthMetrics.filterNot { HealthMetricType.isRemoved(it.metricType) }
        val sleepValues = activeMetrics.filter { it.metricType == HealthMetricType.SLEEP_HOURS.name }
        val bpValues = activeMetrics.filter { it.metricType == HealthMetricType.BLOOD_PRESSURE.name }
        val weightValues = activeMetrics.filter { it.metricType == HealthMetricType.WEIGHT_KG.name }

        val meals = nutritionLogs.filter { it.mealType != MealType.WATER.name }
        val waterEntries = nutritionLogs.filter { it.mealType == MealType.WATER.name || (it.waterMl ?: 0.0) > 0.0 }
        val totalWaterMl = nutritionLogs.sumOf { it.waterMl ?: 0.0 }
        val totalCalories = meals.sumOf { it.calories }
        val mealDays = meals.map { dateFormat.format(Date(it.recordedMillis())) }.distinct().size
        val waterDays = waterEntries.map { dateFormat.format(Date(it.recordedMillis())) }.distinct().size
        val activeDays = activityLogs.map { dateFormat.format(Date(it.recordedMillis())) }.distinct().size

        val totalActiveMinutes = activityLogs.sumOf { it.durationMinutes }
        val totalStepsLogged = activityLogs.sumOf { it.steps ?: 0 }
        val totalDistanceKm = activityLogs.sumOf { it.distanceKm ?: 0.0 }

        val obj = JSONObject().apply {
            if (sleepValues.isNotEmpty()) {
                put("sleep", JSONObject().apply {
                    put("nightsLogged", sleepValues.size)
                    put("avgHours", formatOneDecimal(sleepValues.map { it.value }.average()))
                    put("minHours", formatOneDecimal(sleepValues.minOf { it.value }))
                    put("maxHours", formatOneDecimal(sleepValues.maxOf { it.value }))
                    put("sources", JSONArray(sleepValues.map { it.source }.distinct()))
                })
            } else {
                put("sleep", "NO_DATA")
            }

            if (bpValues.isNotEmpty()) {
                val latestBp = bpValues.maxByOrNull { it.recordedMillis() }
                put("bloodPressure", JSONObject().apply {
                    put("count", bpValues.size)
                    if (latestBp != null) {
                        val dia = latestBp.secondaryValue?.roundToInt()
                        put("latestMmHg", if (dia != null) "${latestBp.value.roundToInt()}/$dia" else "${latestBp.value.roundToInt()}")
                    }
                    put("sources", JSONArray(bpValues.map { it.source }.distinct()))
                })
            }

            if (weightValues.isNotEmpty()) {
                val latestWeight = weightValues.maxByOrNull { it.recordedMillis() }
                put("bodyWeight", JSONObject().apply {
                    put("count", weightValues.size)
                    if (latestWeight != null) {
                        put("latestKg", formatOneDecimal(latestWeight.value))
                    }
                })
            }

            if (meals.isNotEmpty()) {
                put("nutrition", JSONObject().apply {
                    put("mealEntries", meals.size)
                    put("daysWithMeals", mealDays)
                    put("totalLoggedCaloriesKcal", totalCalories.roundToInt())
                    if (mealDays > 0) {
                        put("avgCaloriesPerLoggedDayKcal", (totalCalories / mealDays).roundToInt())
                    }
                    val proteinVals = meals.mapNotNull { it.proteinGrams }
                    val carbsVals = meals.mapNotNull { it.carbsGrams }
                    val fatVals = meals.mapNotNull { it.fatGrams }
                    val fiberVals = meals.mapNotNull { it.fiberGrams }
                    if (proteinVals.isNotEmpty()) put("totalProteinGrams", formatOneDecimal(proteinVals.sum()))
                    if (carbsVals.isNotEmpty()) put("totalCarbsGrams", formatOneDecimal(carbsVals.sum()))
                    if (fatVals.isNotEmpty()) put("totalFatGrams", formatOneDecimal(fatVals.sum()))
                    if (fiberVals.isNotEmpty()) put("totalFiberGrams", formatOneDecimal(fiberVals.sum()))
                    put("accuracyNote", "Logged or AI-photo-estimated meals; approximate only.")
                })
            } else {
                put("nutrition", "NO_DATA")
            }

            if (waterEntries.isNotEmpty() && totalWaterMl > 0.0) {
                put("hydration", JSONObject().apply {
                    put("entries", waterEntries.size)
                    put("daysLogged", waterDays)
                    put("totalWaterMl", totalWaterMl.roundToInt())
                    if (waterDays > 0) {
                        put("avgMlPerLoggedDay", (totalWaterMl / waterDays).roundToInt())
                    }
                })
            } else {
                put("hydration", "NO_DATA")
            }

            if (activityLogs.isNotEmpty()) {
                put("activity", JSONObject().apply {
                    put("sessions", activityLogs.size)
                    put("activeDays", activeDays)
                    put("totalMinutes", totalActiveMinutes)
                    if (totalStepsLogged > 0) put("loggedSteps", totalStepsLogged)
                    if (totalDistanceKm > 0.0) put("totalDistanceKm", formatOneDecimal(totalDistanceKm))
                    put("activityTypes", JSONArray(activityLogs.map { it.activityType }.distinct()))
                    put("sources", JSONArray(activityLogs.map { it.source }.distinct()))
                })
            } else {
                put("activity", "NO_DATA")
            }

            if (hcRecords.isNotEmpty()) {
                put("healthConnectImportedCount", hcRecords.size)
                put("healthConnectMetricTypesPresent", JSONArray(hcRecords.map { it.metricType }.distinct()))
            }
        }

        val totalRecords = activeMetrics.size + nutritionLogs.size + activityLogs.size + hcRecords.size
        return WindowSummary(
            totalRecords = totalRecords,
            sleepCount = sleepValues.size,
            mealCount = meals.size,
            waterEntryCount = waterEntries.size,
            activityCount = activityLogs.size,
            json = obj
        )
    }

    private fun metricForRecordType(type: String): HealthConnectMetric? =
        HealthConnectMetric.entries.firstOrNull { it.name == type }

    private fun HealthMetricDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun NutritionLogDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun ActivityLogDto.recordedMillis(): Long =
        createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: 0L

    private fun formatOneDecimal(value: Double): Double =
        (value * 10.0).roundToInt() / 10.0
}
