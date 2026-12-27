package com.example.data.analytics

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Serializes actual LifeSync AI analytics snapshots and underlying records into CSV and JSON formats.
 * Includes explicit non-clinical disclaimers and missing/incomplete data markers.
 * Protects CSV output against formula injection.
 */
object AnalyticsExporter {

    private const val DISCLAIMER =
        "Descriptive wellness analytics generated from user-recorded database entries only. " +
            "Not a clinical risk score, diagnosis, or medical conclusion. Missing days are left blank and never estimated."

    fun buildSuggestedFileName(snapshot: AnalyticsReportSnapshot, format: ExportFormat): String {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val start = fmt.format(Date(snapshot.range.startDayMillis))
        val end = fmt.format(Date(snapshot.range.endDayMillis))
        val presetTag = snapshot.range.preset.name.lowercase(Locale.US)
        return "lifesync_analytics_${presetTag}_${start}_${end}.${format.extension}"
    }

    fun toJson(snapshot: AnalyticsReportSnapshot, exportedAtMillis: Long = System.currentTimeMillis()): String {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("appName", "LifeSync AI")
            put("exportedAt", isoFmt.format(Date(exportedAtMillis)))
            put("disclaimer", DISCLAIMER)
            put("range", JSONObject().apply {
                put("preset", snapshot.range.preset.name)
                put("startDate", dateFmt.format(Date(snapshot.range.startDayMillis)))
                put("endDate", dateFmt.format(Date(snapshot.range.endDayMillis)))
                put("dayCount", snapshot.range.dayCount)
                put("activeDays", snapshot.activeDaysInRange)
                put("totalRecords", snapshot.totalRecordsInRange)
            })
            put("missingOrIncompleteData", JSONArray().apply {
                snapshot.missingOrIncompleteFlags.forEach { flag ->
                    put(
                        JSONObject().apply {
                            put("category", flag.categoryKey)
                            put("daysWithData", flag.daysWithData)
                            put("totalDays", flag.totalDays)
                            put("status", if (flag.isCompletelyMissing) "MISSING" else "INCOMPLETE")
                        }
                    )
                }
            })
            put("summaries", JSONObject().apply {
                put("sleep", summaryJson("hrs", snapshot.sleepStats, snapshot.sleepCoverage, snapshot.sleepComparison))
                put("hydrationDaily", summaryJson("ml", snapshot.hydrationStats, snapshot.hydrationCoverage, snapshot.hydrationComparison))
                put("nutritionDailyCalories", summaryJson("kcal", snapshot.nutritionStats, snapshot.nutritionCoverage, snapshot.nutritionComparison))
                put("activityDailyMinutes", summaryJson("min", snapshot.activityStats, snapshot.activityCoverage, snapshot.activityComparison))
            })
            put("dailySeries", JSONObject().apply {
                put("sleep", seriesJson(snapshot.sleepSeries))
                put("hydration", seriesJson(snapshot.hydrationSeries))
                put("nutrition", seriesJson(snapshot.nutritionSeries))
                put("activity", seriesJson(snapshot.activitySeries))
            })
            put("records", JSONObject().apply {
                put("healthMetrics", JSONArray().apply {
                    snapshot.healthMetricsInRange.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("metricType", m.metricType)
                            put("value", m.value)
                            if (m.secondaryValue != null) put("secondaryValue", m.secondaryValue)
                            put("unit", m.unit)
                            put("source", m.source)
                            if (!m.note.isNullOrBlank()) put("note", m.note)
                            put("recordedAt", m.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "")
                        })
                    }
                })
                put("nutritionLogs", JSONArray().apply {
                    snapshot.nutritionHistory.forEach { n ->
                        put(JSONObject().apply {
                            put("id", n.id)
                            put("title", n.title)
                            put("mealType", n.mealType)
                            put("calories", n.calories)
                            if (n.proteinGrams != null) put("proteinGrams", n.proteinGrams)
                            if (n.carbsGrams != null) put("carbsGrams", n.carbsGrams)
                            if (n.fatGrams != null) put("fatGrams", n.fatGrams)
                            if (n.fiberGrams != null) put("fiberGrams", n.fiberGrams)
                            if (n.servingSize != null) put("servingSize", n.servingSize)
                            if (n.waterMl != null) put("waterMl", n.waterMl)
                            put("recordedAt", n.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "")
                        })
                    }
                })
                put("hydrationEntries", JSONArray().apply {
                    snapshot.hydrationHistory.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("title", w.title)
                            put("waterMl", w.waterMl ?: 0.0)
                            put("recordedAt", w.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "")
                        })
                    }
                })
                put("activitySessions", JSONArray().apply {
                    snapshot.activityHistory.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("title", a.title)
                            put("activityType", a.activityType)
                            put("durationMinutes", a.durationMinutes)
                            if (a.steps != null) put("steps", a.steps)
                            if (a.distanceKm != null) put("distanceKm", a.distanceKm)
                            if (a.caloriesBurned != null) put("caloriesBurned", a.caloriesBurned)
                            put("source", a.source)
                            put("recordedAt", a.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "")
                        })
                    }
                })
            })
        }
        return root.toString(2)
    }

    fun toCsv(snapshot: AnalyticsReportSnapshot): String {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("# LifeSync AI Analytics Export")
        sb.appendLine("# $DISCLAIMER")
        sb.appendLine("record_category,id,timestamp,type_or_title,value,secondary_value,unit,source,status,note")

        // Underlying recorded entries
        snapshot.healthMetricsInRange.forEach { m ->
            sb.appendRow(
                "HEALTH_METRIC",
                m.id,
                m.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "",
                m.metricType,
                m.value.toString(),
                m.secondaryValue?.toString() ?: "",
                m.unit,
                m.source,
                "RECORDED",
                m.note ?: ""
            )
        }
        snapshot.nutritionHistory.forEach { n ->
            sb.appendRow(
                "NUTRITION",
                n.id,
                n.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "",
                "${n.mealType}: ${n.title}",
                n.calories.toString(),
                n.proteinGrams?.toString() ?: "",
                "kcal",
                "MANUAL_OR_CONFIRMED",
                "RECORDED",
                n.note ?: ""
            )
        }
        snapshot.hydrationHistory.forEach { w ->
            sb.appendRow(
                "HYDRATION",
                w.id,
                w.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "",
                w.title,
                (w.waterMl ?: 0.0).toString(),
                "",
                "ml",
                "MANUAL_OR_WEAR",
                "RECORDED",
                w.note ?: ""
            )
        }
        snapshot.activityHistory.forEach { a ->
            sb.appendRow(
                "ACTIVITY",
                a.id,
                a.createdAt?.toDate()?.let { isoFmt.format(it) } ?: "",
                "${a.activityType}: ${a.title}",
                a.durationMinutes.toString(),
                a.steps?.toString() ?: "",
                "min",
                a.source,
                "RECORDED",
                a.note ?: ""
            )
        }

        // Explicitly flag missing or incomplete categories in CSV as well
        snapshot.missingOrIncompleteFlags.forEach { flag ->
            sb.appendRow(
                "DATA_COMPLETENESS",
                "",
                "",
                flag.categoryKey,
                flag.daysWithData.toString(),
                flag.totalDays.toString(),
                "days",
                "ANALYTICS",
                if (flag.isCompletelyMissing) "MISSING" else "INCOMPLETE",
                ""
            )
        }
        return sb.toString()
    }

    private fun summaryJson(
        unit: String,
        stats: MetricStats,
        coverage: MetricCoverage,
        comparison: MetricComparison
    ): JSONObject = JSONObject().apply {
        put("unit", unit)
        put("recordCount", stats.count)
        put("daysWithData", coverage.daysWithData)
        put("totalDays", coverage.totalDays)
        put("completenessPercent", coverage.completenessPercent)
        put("status", when {
            coverage.isMissing -> "MISSING"
            coverage.isPartial -> "INCOMPLETE"
            else -> "COMPLETE"
        })
        if (stats.average != null) put("average", stats.average) else put("average", JSONObject.NULL)
        if (stats.min != null) put("min", stats.min) else put("min", JSONObject.NULL)
        if (stats.max != null) put("max", stats.max) else put("max", JSONObject.NULL)
        if (comparison.deltaPercent != null) put("deltaPercentVsPrevious", comparison.deltaPercent) else put("deltaPercentVsPrevious", JSONObject.NULL)
    }

    private fun seriesJson(points: List<DailyMetricPoint>): JSONArray = JSONArray().apply {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        points.forEach { pt ->
            put(JSONObject().apply {
                put("date", dateFmt.format(Date(pt.dayStartMillis)))
                if (pt.value != null) put("value", pt.value) else put("value", JSONObject.NULL)
                if (pt.minValue != null) put("min", pt.minValue)
                if (pt.maxValue != null) put("max", pt.maxValue)
                put("recordCount", pt.recordCount)
                put("missing", pt.value == null)
            })
        }
    }

    private fun StringBuilder.appendRow(vararg cells: String) {
        appendLine(cells.joinToString(",") { escapeCsv(it) })
    }

    internal fun escapeCsv(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = neutralized.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }
}
