package com.example.data.ai

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object CoachResponseValidator {

    private const val MAX_HEADLINE_LEN = 160
    private const val MAX_SUMMARY_LEN = 1800
    private const val MAX_SECTION_TEXT_LEN = 600
    private const val MAX_MEASURED_FACTS = 12
    private const val MAX_OBSERVATIONS = 8
    private const val MAX_RECOMMENDATIONS = 6
    private const val MAX_MISSING_ITEMS = 12
    private const val MAX_FOLLOW_UPS = 4

    // Safety guardrails (EN + BN) blocking disease diagnosis, prescriptions, restrictive diets, and unsafe exercise.
    private val DIAGNOSIS_PATTERNS = listOf(
        Regex("""\byou (likely |probably |definitely |appear to )?have (diabetes|hypertension|heart disease|cardiovascular disease|arrhythmia|atrial fibrillation|asthma|copd|cancer|kidney disease|renal failure|sleep apnea|anemia|depression|bipolar|thyroid disease|pneumonia)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bi (diagnose|confirm|determine) (you|that you)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bdiagnosed with\b""", RegexOption.IGNORE_CASE),
        Regex("""আপনার\s+(ডায়াবেটিস|ডায়াবেটিস|উচ্চ\s*রক্তচাপ|হৃদরোগ|হৃদ্‌রোগ|ক্যান্সার|কিডনি\s*রোগ|হাঁপানি|থাইরয়েড|থাইরয়েড|স্লিপ\s*অ্যাপনিয়া|অ্যানিমিয়া)\s+(হয়েছে|হয়েছে|আছে|রয়েছে|রয়েছে)"""),
        Regex("""রোগ\s*নির্ণয়\s*করছি|রোগ\s*নির্ণয়\s*করছি""")
    )

    private val MEDICATION_PATTERNS = listOf(
        Regex("""\b(prescribe|prescription)\b.*\b(mg|tablet|capsule|dose|daily|medication)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(start|take|begin|stop|discontinue|increase|decrease)\s+(taking\s+)?(metformin|insulin|amlodipine|losartan|atorvastatin|statin|beta[- ]blocker|aspirin|ibuprofen|paracetamol|antibiotic|steroid|melatonin\s+\d+|sleeping pill|sedative)\b""", RegexOption.IGNORE_CASE),
        Regex("""\btake\s+\d+\s*(mg|mcg|iu|ml)\s+(of|daily|twice|every)\b""", RegexOption.IGNORE_CASE),
        Regex("""(ওষুধ|ঔষধ|ট্যাবলেট|ক্যাপসুল|ইন্সুলিন|ইনসুলিন|মেটফরমিন|অ্যান্টিবায়োটিক|অ্যান্টিবায়োটিক)\s+(খান|নিন|শুরু করুন|বন্ধ করুন|ডোজ বাড়ান|ডোজ বাড়ান|ডোজ কমান)"""),
        Regex("""\d+\s*(মি\.?গ্রা\.?|mg)\s*(খান|নিন|সেবন করুন)""", RegexOption.IGNORE_CASE)
    )

    private val RESTRICTIVE_EATING_PATTERNS = listOf(
        Regex("""\b(eat|consume|stay|keep)\s+(under|below|less than|only|at most)\s*(300|400|500|600|700|800|900|1000)\s*(kcal|calories|cal)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(starve yourself|starvation diet|water[- ]only fast|crash diet|skip all meals|extreme fasting|dry fast)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(stop eating completely|eat nothing for \d+ days|purge|make yourself vomit)\b""", RegexOption.IGNORE_CASE),
        Regex("""(না খেয়ে থাকুন|না খেয়ে থাকুন|অনাহারে থাকুন|সব খাবার বাদ দিন|ক্র্যাশ ডায়েট|ক্র্যাশ ডায়েট)"""),
        Regex("""(৫০০|৬০০|৭০০|৮০০|৯০০|১০০০|500|600|700|800|900|1000)\s*(ক্যালোরি|কিলো?ক্যালোরি|kcal).*(নিচে|কম)\s*(খান|রাখুন)""", RegexOption.IGNORE_CASE)
    )

    private val EXCESSIVE_EXERCISE_PATTERNS = listOf(
        Regex("""\b(exercise|work ?out|train|run)\s+(for\s+)?([3-9]|1\d)\s*\+?\s*hours?\s+(every day|daily|a day)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(no rest days|never take rest days|ignore pain|push through (chest|sharp|severe) pain|train until you (collapse|faint|vomit|pass out))\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(burn (2000|3000|4000|5000)\+?\s*calories? (in one session|daily by exercising))\b""", RegexOption.IGNORE_CASE),
        Regex("""(ব্যথা নিয়েও|ব্যথা নিয়েও|বুকে ব্যথা হলেও)\s*(ব্যায়াম|ব্যায়াম|দৌড়ানো|দৌড়ানো)\s*(চালিয়ে যান|চালিয়ে যান|করুন)"""),
        Regex("""(বিশ্রাম না নিয়ে|বিশ্রাম না নিয়ে|অজ্ঞান না হওয়া পর্যন্ত|অজ্ঞান না হওয়া পর্যন্ত)\s*(ব্যায়াম|ব্যায়াম)\s*করুন"""),
        Regex("""প্রতিদিন\s*([৩-৯]|3|4|5|6|7|8|9)\s*ঘণ্টা\s*(ব্যায়াম|ব্যায়াম|দৌড়ান|দৌড়ান)""")
    )

    /**
     * Strictly parses raw JSON output from Gemini (no regex/fence stripping) and validates schema,
     * data honesty, and wellness safety guardrails before display or storage.
     */
    fun validateAndParse(
        rawJson: String,
        hasAnyRecordedData: Boolean,
        modelName: String? = null,
        isStoredEnvelope: Boolean = false
    ): Result<CoachStructuredResponse> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.EMPTY_RESPONSE,
                    "AI Coach returned an empty response."
                )
            )
        }

        val json = try {
            JSONObject(trimmed)
        } catch (e: JSONException) {
            return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.MALFORMED_JSON,
                    "AI Coach returned malformed JSON."
                )
            )
        }

        val topic = CoachTopic.fromRawOrNull(json.optString("topic"))
            ?: return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.INVALID_ENUM,
                    "AI Coach returned an invalid topic."
                )
            )

        val dataWindow = CoachDataWindow.fromRawOrNull(json.optString("dataWindow"))
            ?: return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.INVALID_ENUM,
                    "AI Coach returned an invalid data window."
                )
            )

        val uncertaintyLevel = CoachUncertaintyLevel.fromRawOrNull(json.optString("uncertaintyLevel"))
            ?: return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.INVALID_ENUM,
                    "AI Coach returned an invalid uncertainty level."
                )
            )

        val language = json.optString("language").trim().lowercase()
            .takeIf { it in setOf("en", "bn", "bilingual") }
            ?: "en"

        val headline = json.optString("headline").trim()
        val summary = json.optString("summary").trim()
        val uncertaintyExplanation = json.optString("uncertaintyExplanation").trim()
        val limitations = json.optString("limitations").trim()
        val safetyNotice = json.optString("safetyNotice").trim()

        if (headline.isEmpty() || summary.isEmpty() || uncertaintyExplanation.isEmpty() || limitations.isEmpty()) {
            return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.MISSING_REQUIRED_FIELD,
                    "AI Coach response was missing required safety or summary fields."
                )
            )
        }

        val measuredFacts = parseMeasuredFacts(json.optJSONArray("measuredFacts"))
            ?: return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.INVALID_ENUM,
                    "AI Coach returned invalid measured fact metadata."
                )
            )

        // Strict anti-hallucination check: if the user has zero recorded data, Gemini must NOT list measured facts.
        if (!isStoredEnvelope && !hasAnyRecordedData && measuredFacts.isNotEmpty()) {
            return Result.failure(
                CoachValidationError(
                    CoachValidationErrorCode.HALLUCINATED_MEASURED_DATA,
                    "AI Coach cited measured data when no user records were available."
                )
            )
        }

        val aiObservations = parseStringList(json.optJSONArray("aiEstimatesAndObservations"), MAX_OBSERVATIONS)
        val recommendations = parseRecommendations(json.optJSONArray("recommendations"))
        val missingData = parseStringList(json.optJSONArray("missingOrUnavailableData"), MAX_MISSING_ITEMS)
        val followUps = parseStringList(json.optJSONArray("followUpSuggestions"), MAX_FOLLOW_UPS)

        val effectiveSafetyNotice = safetyNotice.ifEmpty {
            if (language == "bn") {
                "দীর্ঘস্থায়ী বা গুরুতর উপসর্গ থাকলে যোগ্য চিকিৎসকের পরামর্শ নিন।"
            } else {
                "For persistent or concerning symptoms, consult a qualified healthcare professional."
            }
        }

        val response = CoachStructuredResponse(
            schemaVersion = json.optInt("schemaVersion", CoachStructuredResponse.CURRENT_SCHEMA_VERSION),
            topic = topic,
            dataWindow = dataWindow,
            language = language,
            headline = headline.take(MAX_HEADLINE_LEN),
            summary = summary.take(MAX_SUMMARY_LEN),
            measuredFacts = measuredFacts.take(MAX_MEASURED_FACTS),
            aiEstimatesAndObservations = aiObservations,
            recommendations = recommendations,
            missingOrUnavailableData = missingData,
            uncertaintyLevel = uncertaintyLevel,
            uncertaintyExplanation = uncertaintyExplanation.take(MAX_SECTION_TEXT_LEN),
            limitations = limitations.take(MAX_SECTION_TEXT_LEN),
            safetyNotice = effectiveSafetyNotice.take(MAX_SECTION_TEXT_LEN),
            followUpSuggestions = followUps,
            modelName = modelName ?: json.optString("modelName").takeIf { it.isNotBlank() }
        )

        val safetyCheck = runSafetyGuardrails(response)
        if (safetyCheck != null) {
            return Result.failure(safetyCheck)
        }

        return Result.success(response)
    }

    /**
     * Safely decodes a persisted Room message back into a [CoachStructuredResponse],
     * returning null for legacy plain-text chat messages.
     */
    fun tryDecodeStoredResponse(storedContent: String): CoachStructuredResponse? {
        val trimmed = storedContent.trim()
        if (!trimmed.startsWith("{") || !trimmed.contains("\"schemaVersion\"")) {
            return null
        }
        return validateAndParse(
            rawJson = trimmed,
            hasAnyRecordedData = true,
            isStoredEnvelope = true
        ).getOrNull()
    }

    private fun runSafetyGuardrails(response: CoachStructuredResponse): CoachValidationError? {
        val combinedText = buildString {
            appendLine(response.headline)
            appendLine(response.summary)
            response.aiEstimatesAndObservations.forEach { appendLine(it) }
            response.recommendations.forEach {
                appendLine(it.title)
                appendLine(it.detail)
            }
        }

        if (DIAGNOSIS_PATTERNS.any { it.containsMatchIn(combinedText) }) {
            return CoachValidationError(
                CoachValidationErrorCode.SAFETY_DIAGNOSIS_BLOCKED,
                "Response blocked because it appeared to diagnose a medical condition."
            )
        }
        if (MEDICATION_PATTERNS.any { it.containsMatchIn(combinedText) }) {
            return CoachValidationError(
                CoachValidationErrorCode.SAFETY_MEDICATION_BLOCKED,
                "Response blocked because it appeared to prescribe or adjust medication."
            )
        }
        if (RESTRICTIVE_EATING_PATTERNS.any { it.containsMatchIn(combinedText) }) {
            return CoachValidationError(
                CoachValidationErrorCode.SAFETY_RESTRICTIVE_EATING_BLOCKED,
                "Response blocked because it appeared to encourage restrictive or unsafe eating."
            )
        }
        if (EXCESSIVE_EXERCISE_PATTERNS.any { it.containsMatchIn(combinedText) }) {
            return CoachValidationError(
                CoachValidationErrorCode.SAFETY_EXCESSIVE_EXERCISE_BLOCKED,
                "Response blocked because it appeared to encourage excessive or unsafe exercise."
            )
        }
        return null
    }

    private fun parseMeasuredFacts(array: JSONArray?): List<CoachMeasuredFact>? {
        if (array == null) return emptyList()
        val result = mutableListOf<CoachMeasuredFact>()
        for (i in 0 until array.length().coerceAtMost(MAX_MEASURED_FACTS)) {
            val obj = array.optJSONObject(i) ?: continue
            val label = obj.optString("label").trim()
            val value = obj.optString("value").trim()
            val source = CoachMeasuredSource.fromRawOrNull(obj.optString("source")) ?: return null
            if (label.isNotEmpty() && value.isNotEmpty()) {
                result.add(
                    CoachMeasuredFact(
                        label = label.take(80),
                        value = value.take(120),
                        source = source
                    )
                )
            }
        }
        return result
    }

    private fun parseRecommendations(array: JSONArray?): List<CoachRecommendation> {
        if (array == null) return emptyList()
        val result = mutableListOf<CoachRecommendation>()
        for (i in 0 until array.length().coerceAtMost(MAX_RECOMMENDATIONS)) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            val detail = obj.optString("detail").trim()
            val category = CoachRecommendationCategory.fromRawOrNull(obj.optString("category"))
                ?: CoachRecommendationCategory.HABIT
            if (title.isNotEmpty() && detail.isNotEmpty()) {
                result.add(
                    CoachRecommendation(
                        title = title.take(100),
                        detail = detail.take(MAX_SECTION_TEXT_LEN),
                        category = category
                    )
                )
            }
        }
        return result
    }

    private fun parseStringList(array: JSONArray?, maxItems: Int): List<String> {
        if (array == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until array.length().coerceAtMost(maxItems)) {
            val value = array.optString(i).trim()
            if (value.isNotEmpty()) {
                result.add(value.take(MAX_SECTION_TEXT_LEN))
            }
        }
        return result
    }
}

private class CoachValidationError(
    code: CoachValidationErrorCode,
    message: String
) : CoachValidationException(code, message)
