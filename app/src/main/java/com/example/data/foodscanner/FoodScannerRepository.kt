package com.example.data.foodscanner

import android.graphics.Bitmap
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

private const val TAG = "FoodScannerRepo"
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

interface FoodImageAnalyzer {
    suspend fun analyzeFoodImage(
        bitmap: Bitmap,
        appLanguage: AppLanguage
    ): Result<FoodScanAnalysisResult>
}

class FoodScannerRepository : FoodImageAnalyzer {

    private val foodItemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Clear common food name"),
            "banglaName" to Schema.string(description = "Bengali dish name if applicable, else empty string", nullable = true),
            "servingSize" to Schema.string(description = "Approximate visual portion description such as '1 medium bowl (~220g)' or '2 pieces'"),
            "estimatedCalories" to Schema.double(description = "Approximate kilocalories for the visible portion"),
            "calorieRangeMin" to Schema.double(description = "Lower bound of approximate calories accounting for uncertainty"),
            "calorieRangeMax" to Schema.double(description = "Upper bound of approximate calories accounting for uncertainty"),
            "proteinGrams" to Schema.double(description = "Approximate protein in grams"),
            "carbsGrams" to Schema.double(description = "Approximate carbohydrates in grams"),
            "fatGrams" to Schema.double(description = "Approximate fat in grams"),
            "fiberGrams" to Schema.double(description = "Approximate dietary fiber in grams"),
            "uncertainty" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Portion and nutrition estimation uncertainty"
            ),
            "uncertaintyNote" to Schema.string(description = "Short honest reason for uncertainty, e.g. hidden oil, ghee, sauce, or plate depth"),
            "isBengaliDish" to Schema.boolean(description = "True if this is a Bangladeshi or Bengali regional dish")
        ),
        optionalProperties = listOf("banglaName", "calorieRangeMin", "calorieRangeMax")
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "noFoodDetected" to Schema.boolean(description = "True if the photo does not clearly contain edible food or drinks"),
            "mealSummaryTitle" to Schema.string(description = "Short title summarizing the visible meal"),
            "suggestedMealType" to Schema.enumeration(
                values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK"),
                description = "Most likely meal category"
            ),
            "overallUncertainty" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Overall estimation uncertainty for the meal"
            ),
            "overallDisclaimer" to Schema.string(description = "Honest reminder that photos cannot measure exact weight or calories"),
            "items" to Schema.array(
                items = foodItemSchema,
                description = "Each distinct visible food item on the plate or table"
            )
        )
    )

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are LifeSync AI's nutrition vision assistant specialized in both global and Bangladeshi / South Asian cuisine.
            Recognize dishes accurately including steamed rice (ভাত), masoor/mug dal (ডাল), hilsa curry (ইলিশ), rui/katla fish bhuna, chicken/beef curry (মুরগি/গরুর মাংস), beef kala bhuna, khichuri (খিচুড়ি), kacchi biryani (কাচ্চি বিরিয়ানি), tehari (তেহারি), polao, alu/begun/shutki/dim bhorta (ভর্তা), shak bhaji (শাক ভাজি), paratha (পরোটা), roti (রুটি), singara (সিঙ্গারা), samosa, haleem, fuchka, chotpoti, mishti doi, milk tea (চা), salads, fruits, and snacks.
            Rules:
            1. Identify EVERY distinct visible food item separately in the items array.
            2. If the image does NOT clearly show edible food or drink (e.g., blank photo, object, person, blurry/unrecognizable), set noFoodDetected = true and return an empty items array. Never invent food items.
            3. NEVER claim exact weights or exact calories. All portions, calories, and macros are approximate visual estimates.
            4. Always provide honest calorieRangeMin and calorieRangeMax bounds and explain uncertainty (oil, ghee, coconut milk, sugar, gravy depth, hidden ingredients, container size) in uncertaintyNote.
            5. Include dietary fiberGrams thoughtfully (dal, vegetables, shak, fruits, whole grains).
            6. Provide Bengali names in banglaName when applicable.
            7. Output strictly conforming JSON matching the schema.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        // Multi-item Bangladeshi plates share budget with thinking tokens
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400)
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
            Log.w(TAG, "Primary food scan model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary food scan model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL_NAME) }
    }

    override suspend fun analyzeFoodImage(
        bitmap: Bitmap,
        appLanguage: AppLanguage
    ): Result<FoodScanAnalysisResult> {
        return try {
            val languageHint = if (appLanguage == AppLanguage.BENGALI) {
                "Prefer Bengali (বাংলা) or bilingual labels for mealSummaryTitle, servingSize, uncertaintyNote, and overallDisclaimer."
            } else {
                "Write mealSummaryTitle, servingSize, uncertaintyNote, and overallDisclaimer in clear English (keep banglaName in Bengali script when applicable)."
            }

            val prompt = content {
                image(bitmap)
                text(
                    "Analyze this meal photo carefully. Identify all visible food items (especially Bangladeshi/South Asian dishes if present), estimate approximate portions and nutrition including fiber, state honest uncertainty ranges, and never claim exact weight or exact calories. $languageHint"
                )
            }

            val (rawJson, modelUsed) = runWithFallback { model, name ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString() to name
            }

            FoodScanResponseParser.parse(rawJson = rawJson, modelUsed = modelUsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI food image analysis failed", e)
            Result.failure(e)
        }
    }
}
