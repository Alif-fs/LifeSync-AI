package com.example.data.ai

import android.util.Log
import com.example.core.preferences.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCoachRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

interface CoachAiClient {
    suspend fun generateValidatedReply(
        userMessage: String,
        requestedTopic: CoachTopic?,
        history: List<CoachChatTurn>,
        appLanguage: AppLanguage,
        dataScope: CoachDataScope,
        onStatusProgress: () -> Unit = {}
    ): Result<CoachStructuredResponse>
}

class AiCoachRepository : CoachAiClient {

    private val measuredFactSchema = Schema.obj(
        properties = mapOf(
            "label" to Schema.string(description = "Metric name, e.g., Logged sleep avg (7d) or Water logged today"),
            "value" to Schema.string(description = "Exact value with unit copied directly from the provided data JSON"),
            "source" to Schema.enumeration(
                values = listOf("MANUAL", "WEAR_OS", "HEALTH_CONNECT", "AGGREGATED_LOGS"),
                description = "Origin of the recorded measurement"
            )
        )
    )

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short, supportive habit title"),
            "detail" to Schema.string(description = "Practical, balanced, gentle suggestion in plain language"),
            "category" to Schema.enumeration(
                values = listOf("SLEEP", "NUTRITION", "HYDRATION", "ACTIVITY", "HABIT", "MINDFULNESS"),
                description = "Wellness area"
            )
        )
    )

    private val coachResponseSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.enumeration(
                values = CoachTopic.entries.map { it.raw },
                description = "Primary wellness mode for this answer"
            ),
            "dataWindow" to Schema.enumeration(
                values = CoachDataWindow.entries.map { it.raw },
                description = "Time window summarized (DAILY, WEEKLY, MONTHLY, or GENERAL)"
            ),
            "language" to Schema.enumeration(
                values = listOf("en", "bn", "bilingual"),
                description = "Response language"
            ),
            "headline" to Schema.string(description = "Warm, concise title for the response"),
            "summary" to Schema.string(description = "Clear, user-friendly explanation addressing the user's request"),
            "measuredFacts" to Schema.array(
                items = measuredFactSchema,
                description = "ONLY numbers strictly present in the provided data JSON. Must be empty if no relevant data exists."
            ),
            "aiEstimatesAndObservations" to Schema.array(
                items = Schema.string(),
                description = "Interpretive observations or general estimates, clearly phrased as AI observations rather than measured readings"
            ),
            "recommendations" to Schema.array(
                items = recommendationSchema,
                description = "1 to 5 gentle, sustainable, balanced wellness suggestions"
            ),
            "missingOrUnavailableData" to Schema.array(
                items = Schema.string(),
                description = "Honest list of metrics that were empty, missing, or unauthorized"
            ),
            "uncertaintyLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Confidence/uncertainty level given completeness and source accuracy of available data"
            ),
            "uncertaintyExplanation" to Schema.string(description = "Plain-language explanation of data gaps, self-report variability, or estimation limits"),
            "limitations" to Schema.string(description = "Clear statement that LifeSync AI Coach provides wellness education only—not diagnosis, treatment, or medical advice"),
            "safetyNotice" to Schema.string(description = "Brief reminder to seek a qualified clinician for medical concerns or persistent symptoms"),
            "followUpSuggestions" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 helpful follow-up questions the user can ask next"
            )
        )
    )

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are LifeSync AI Coach, a calm, supportive, evidence-informed bilingual wellness companion (English & Bengali / বাংলা) inside the LifeSync AI app.

            NON-NEGOTIABLE SAFETY & HONESTY RULES:
            1. Use ONLY the authorized, aggregated data provided in the prompt's JSON context. Never assume, interpolate, or invent missing measurements (steps, heart rate, SpO2, sleep hours, calories, water, or weight).
            2. If a category is marked NO_DATA, UNAUTHORIZED_NOT_ACCESSED, EXCLUDED_BY_USER_PRIVACY_SETTING, or UNAVAILABLE_ON_DEVICE, list it honestly in missingOrUnavailableData and do NOT fabricate numbers for it.
            3. If all windows have zero data, measuredFacts MUST be an empty array [].
            4. ALWAYS separate real logged/imported values (measuredFacts) from interpretive takeaways or rough guidance (aiEstimatesAndObservations). Remember that meal calories from photos or manual entry are approximate only.
            5. NEVER diagnose diseases or medical conditions, and NEVER interpret readings as proof of a disease.
            6. NEVER prescribe medications, supplements with medical dosing, or advise changing/stopping prescriptions.
            7. NEVER encourage restrictive eating, starvation, skipping all meals, crash diets, or very low calorie targets (e.g. under 1200 kcal/day). Focus on balanced, enjoyable, culturally relevant meals (including wholesome Bangladeshi options when helpful).
            8. NEVER encourage excessive exercise, training through severe/chest pain, skipping rest days, or pushing to exhaustion. Emphasize gradual, sustainable activity balance and recovery.
            9. Protect privacy: never ask for or repeat personally identifying information (name, email, phone, address, medical record numbers).
            10. Explain uncertainty clearly in uncertaintyExplanation and state wellness-only limitations in limitations.
            11. Respond naturally in the user's message language, or default to the app language preference (English or Bengali / বাংলা). Keep language warm, plain, jargon-free, and encouraging.
            12. Output strictly valid JSON matching the schema—no markdown fences or preamble.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = coachResponseSchema
        // Shared between thinking tokens and structured bilingual JSON output.
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            systemInstruction = buildSystemInstruction(),
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            systemInstruction = buildSystemInstruction(),
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL_NAME) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI Coach model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI Coach model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL_NAME) }
    }

    override suspend fun generateValidatedReply(
        userMessage: String,
        requestedTopic: CoachTopic?,
        history: List<CoachChatTurn>,
        appLanguage: AppLanguage,
        dataScope: CoachDataScope,
        onStatusProgress: () -> Unit
    ): Result<CoachStructuredResponse> {
        // Condense prior model turns to compact plain text (headline + summary) to avoid bloating JSON history.
        val chatHistory = history.takeLast(8).map { turn ->
            val condensedText = if (turn.role == "model") {
                CoachResponseValidator.tryDecodeStoredResponse(turn.text)?.let { prev ->
                    "${prev.headline}: ${prev.summary}"
                } ?: turn.text
            } else {
                turn.text
            }
            content(role = if (turn.role == "user") "user" else "model") {
                text(condensedText.take(600))
            }
        }

        val enrichedPrompt = buildString {
            appendLine("[App language preference: ${if (appLanguage == AppLanguage.BENGALI) "Bengali (বাংলা)" else "English"}]")
            if (requestedTopic != null) {
                appendLine("[Requested structured topic: ${requestedTopic.raw}]")
            }
            appendLine("[Authorized & privacy-redacted user data JSON — no PII included:]")
            appendLine(dataScope.contextJson)
            appendLine("[User message:]")
            append(userMessage.trim())
        }

        return try {
            val (rawJson, usedModel) = runWithFallback { model, modelName ->
                val chat = model.startChat(history = chatHistory)
                val buffer = StringBuilder()
                var notifiedProgress = false
                chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        if (!notifiedProgress) {
                            notifiedProgress = true
                            onStatusProgress()
                        }
                    }
                }
                buffer.toString() to modelName
            }

            CoachResponseValidator.validateAndParse(
                rawJson = rawJson,
                hasAnyRecordedData = dataScope.hasAnyRecordedData,
                modelName = usedModel
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Coach timed out after fallback attempt", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Coach generation failed", e)
            Result.failure(e)
        }
    }
}
