package com.example.data.ai

import org.json.JSONArray
import org.json.JSONObject

enum class CoachTopic(val raw: String) {
    DAILY_SUMMARY("DAILY_SUMMARY"),
    SLEEP_OBSERVATIONS("SLEEP_OBSERVATIONS"),
    NUTRITION_EDUCATION("NUTRITION_EDUCATION"),
    HYDRATION_REMINDER("HYDRATION_REMINDER"),
    ACTIVITY_BALANCE("ACTIVITY_BALANCE"),
    WEEKLY_REPORT("WEEKLY_REPORT"),
    MONTHLY_REPORT("MONTHLY_REPORT"),
    HABIT_RECOMMENDATIONS("HABIT_RECOMMENDATIONS"),
    GENERAL_QA("GENERAL_QA");

    companion object {
        fun fromRawOrNull(raw: String?): CoachTopic? =
            entries.firstOrNull { it.raw.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class CoachDataWindow(val raw: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    GENERAL("GENERAL");

    companion object {
        fun fromRawOrNull(raw: String?): CoachDataWindow? =
            entries.firstOrNull { it.raw.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class CoachUncertaintyLevel(val raw: String) {
    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH");

    companion object {
        fun fromRawOrNull(raw: String?): CoachUncertaintyLevel? =
            entries.firstOrNull { it.raw.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class CoachMeasuredSource(val raw: String) {
    MANUAL("MANUAL"),
    WEAR_OS("WEAR_OS"),
    HEALTH_CONNECT("HEALTH_CONNECT"),
    AGGREGATED_LOGS("AGGREGATED_LOGS");

    companion object {
        fun fromRawOrNull(raw: String?): CoachMeasuredSource? =
            entries.firstOrNull { it.raw.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class CoachRecommendationCategory(val raw: String) {
    SLEEP("SLEEP"),
    NUTRITION("NUTRITION"),
    HYDRATION("HYDRATION"),
    ACTIVITY("ACTIVITY"),
    HABIT("HABIT"),
    MINDFULNESS("MINDFULNESS");

    companion object {
        fun fromRawOrNull(raw: String?): CoachRecommendationCategory? =
            entries.firstOrNull { it.raw.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class CoachMeasuredFact(
    val label: String,
    val value: String,
    val source: CoachMeasuredSource
)

data class CoachRecommendation(
    val title: String,
    val detail: String,
    val category: CoachRecommendationCategory
)

data class CoachStructuredResponse(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val topic: CoachTopic,
    val dataWindow: CoachDataWindow,
    val language: String,
    val headline: String,
    val summary: String,
    val measuredFacts: List<CoachMeasuredFact>,
    val aiEstimatesAndObservations: List<String>,
    val recommendations: List<CoachRecommendation>,
    val missingOrUnavailableData: List<String>,
    val uncertaintyLevel: CoachUncertaintyLevel,
    val uncertaintyExplanation: String,
    val limitations: String,
    val safetyNotice: String,
    val followUpSuggestions: List<String>,
    val modelName: String? = null
) {
    fun toStorageJson(): String = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("topic", topic.raw)
        put("dataWindow", dataWindow.raw)
        put("language", language)
        put("headline", headline)
        put("summary", summary)
        put("measuredFacts", JSONArray().apply {
            measuredFacts.forEach { fact ->
                put(
                    JSONObject().apply {
                        put("label", fact.label)
                        put("value", fact.value)
                        put("source", fact.source.raw)
                    }
                )
            }
        })
        put("aiEstimatesAndObservations", JSONArray(aiEstimatesAndObservations))
        put("recommendations", JSONArray().apply {
            recommendations.forEach { rec ->
                put(
                    JSONObject().apply {
                        put("title", rec.title)
                        put("detail", rec.detail)
                        put("category", rec.category.raw)
                    }
                )
            }
        })
        put("missingOrUnavailableData", JSONArray(missingOrUnavailableData))
        put("uncertaintyLevel", uncertaintyLevel.raw)
        put("uncertaintyExplanation", uncertaintyExplanation)
        put("limitations", limitations)
        put("safetyNotice", safetyNotice)
        put("followUpSuggestions", JSONArray(followUpSuggestions))
        if (!modelName.isNullOrBlank()) {
            put("modelName", modelName)
        }
    }.toString()

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

sealed class CoachValidationException(
    val code: CoachValidationErrorCode,
    override val message: String
) : Exception(message)

enum class CoachValidationErrorCode {
    EMPTY_RESPONSE,
    MALFORMED_JSON,
    MISSING_REQUIRED_FIELD,
    INVALID_ENUM,
    SAFETY_DIAGNOSIS_BLOCKED,
    SAFETY_MEDICATION_BLOCKED,
    SAFETY_RESTRICTIVE_EATING_BLOCKED,
    SAFETY_EXCESSIVE_EXERCISE_BLOCKED,
    HALLUCINATED_MEASURED_DATA
}

data class CoachDataScope(
    val dailyRecordCount: Int,
    val weeklyRecordCount: Int,
    val monthlyRecordCount: Int,
    val authorizedHealthConnectTypes: Int,
    val totalHealthConnectTypes: Int,
    val includesHealthConnect: Boolean,
    val includesWearOsRecords: Boolean,
    val hasAnyRecordedData: Boolean,
    val missingCategories: List<String>,
    val contextJson: String
)

data class CoachChatTurn(
    val role: String,
    val text: String
)
