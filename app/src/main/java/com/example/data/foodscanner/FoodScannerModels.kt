package com.example.data.foodscanner

import com.example.data.remote.MealType
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

enum class UncertaintyLevel {
    LOW,
    MEDIUM,
    HIGH;

    companion object {
        fun fromRaw(raw: String?): UncertaintyLevel = when (raw?.trim()?.uppercase()) {
            "LOW" -> LOW
            "HIGH" -> HIGH
            else -> MEDIUM
        }
    }
}

data class ScannedFoodItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val banglaName: String? = null,
    val servingSize: String,
    val servingMultiplier: Double = 1.0,
    val baseCalories: Double,
    val baseProteinGrams: Double,
    val baseCarbsGrams: Double,
    val baseFatGrams: Double,
    val baseFiberGrams: Double,
    val calorieRangeMin: Double? = null,
    val calorieRangeMax: Double? = null,
    val uncertainty: UncertaintyLevel = UncertaintyLevel.MEDIUM,
    val uncertaintyNote: String = "",
    val isBengaliDish: Boolean = false,
    val isManuallyEdited: Boolean = false,
    val rejected: Boolean = false
) {
    private fun scale(value: Double): Double = (value * servingMultiplier).coerceAtLeast(0.0)

    val estimatedCalories: Double get() = scale(baseCalories)
    val estimatedProteinGrams: Double get() = scale(baseProteinGrams)
    val estimatedCarbsGrams: Double get() = scale(baseCarbsGrams)
    val estimatedFatGrams: Double get() = scale(baseFatGrams)
    val estimatedFiberGrams: Double get() = scale(baseFiberGrams)
    val scaledRangeMin: Double? get() = calorieRangeMin?.let { scale(it) }
    val scaledRangeMax: Double? get() = calorieRangeMax?.let { scale(it) }
}

data class MealNutritionTotals(
    val activeItemCount: Int,
    val rejectedItemCount: Int,
    val approximateCalories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val rangeMinCalories: Double?,
    val rangeMaxCalories: Double?,
    val servingSummary: String
)

data class FoodScanAnalysisResult(
    val mealSummaryTitle: String,
    val suggestedMealType: MealType,
    val items: List<ScannedFoodItem>,
    val overallUncertainty: UncertaintyLevel,
    val overallDisclaimer: String,
    val noFoodDetected: Boolean,
    val modelUsed: String,
    val isConfirmedByUser: Boolean = false
) {
    fun computeActiveTotals(): MealNutritionTotals {
        val active = items.filterNot { it.rejected }
        val rejectedCount = items.count { it.rejected }
        val rangeMins = active.mapNotNull { it.scaledRangeMin }
        val rangeMaxs = active.mapNotNull { it.scaledRangeMax }
        val hasFullRange = active.isNotEmpty() && rangeMins.size == active.size && rangeMaxs.size == active.size

        val servingSummary = active.joinToString(", ") { item ->
            val multSuffix = if (item.servingMultiplier != 1.0) {
                val formatted = if (item.servingMultiplier % 1.0 == 0.0) {
                    "${item.servingMultiplier.toInt()}× "
                } else {
                    "${((item.servingMultiplier * 10).roundToInt() / 10.0)}× "
                }
                "$formatted${item.servingSize}"
            } else {
                item.servingSize
            }
            "${item.name} ($multSuffix)"
        }.take(120)

        return MealNutritionTotals(
            activeItemCount = active.size,
            rejectedItemCount = rejectedCount,
            approximateCalories = active.sumOf { it.estimatedCalories },
            proteinGrams = active.sumOf { it.estimatedProteinGrams },
            carbsGrams = active.sumOf { it.estimatedCarbsGrams },
            fatGrams = active.sumOf { it.estimatedFatGrams },
            fiberGrams = active.sumOf { it.estimatedFiberGrams },
            rangeMinCalories = if (hasFullRange) rangeMins.sum() else null,
            rangeMaxCalories = if (hasFullRange) rangeMaxs.sum() else null,
            servingSummary = servingSummary
        )
    }
}

sealed class FoodScanValidationError : Exception() {
    data object EmptyResponse : FoodScanValidationError()
    data class MalformedJson(val detail: String) : FoodScanValidationError()
    data object MissingItems : FoodScanValidationError()
    data class OutOfRangeValue(val field: String) : FoodScanValidationError()
}

object FoodScanResponseParser {
    private const val MAX_ITEM_CALORIES = 10000.0
    private const val MAX_ITEM_PROTEIN = 500.0
    private const val MAX_ITEM_CARBS = 1000.0
    private const val MAX_ITEM_FAT = 500.0
    private const val MAX_ITEM_FIBER = 200.0
    private const val MAX_ITEMS_COUNT = 25

    fun parse(rawJson: String, modelUsed: String): Result<FoodScanAnalysisResult> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(FoodScanValidationError.EmptyResponse)
        }

        val root = try {
            JSONObject(trimmed)
        } catch (e: Exception) {
            return Result.failure(
                FoodScanValidationError.MalformedJson(e.message ?: "Invalid JSON format")
            )
        }

        val noFoodDetected = root.optBoolean("noFoodDetected", false)
        val mealSummaryTitle = root.optString("mealSummaryTitle", "")
            .trim()
            .take(80)
        val suggestedMealType = when (root.optString("suggestedMealType", "LUNCH").trim().uppercase()) {
            "BREAKFAST" -> MealType.BREAKFAST
            "DINNER" -> MealType.DINNER
            "SNACK" -> MealType.SNACK
            else -> MealType.LUNCH
        }
        val overallUncertainty = UncertaintyLevel.fromRaw(root.optString("overallUncertainty", "MEDIUM"))
        val overallDisclaimer = root.optString("overallDisclaimer", "")
            .trim()
            .ifBlank {
                "Image-based estimates are approximate and cannot measure exact weight, oil, or calories. Please verify before saving."
            }
            .take(300)

        if (noFoodDetected) {
            return Result.success(
                FoodScanAnalysisResult(
                    mealSummaryTitle = "",
                    suggestedMealType = suggestedMealType,
                    items = emptyList(),
                    overallUncertainty = UncertaintyLevel.HIGH,
                    overallDisclaimer = overallDisclaimer,
                    noFoodDetected = true,
                    modelUsed = modelUsed,
                    isConfirmedByUser = false
                )
            )
        }

        val itemsArray = root.optJSONArray("items")
            ?: return Result.failure(FoodScanValidationError.MissingItems)

        if (itemsArray.length() == 0) {
            return Result.success(
                FoodScanAnalysisResult(
                    mealSummaryTitle = "",
                    suggestedMealType = suggestedMealType,
                    items = emptyList(),
                    overallUncertainty = UncertaintyLevel.HIGH,
                    overallDisclaimer = overallDisclaimer,
                    noFoodDetected = true,
                    modelUsed = modelUsed,
                    isConfirmedByUser = false
                )
            )
        }

        val parsedItems = mutableListOf<ScannedFoodItem>()
        val count = minOf(itemsArray.length(), MAX_ITEMS_COUNT)
        for (i in 0 until count) {
            val obj = itemsArray.optJSONObject(i)
                ?: return Result.failure(FoodScanValidationError.MalformedJson("Item $i is not an object"))

            val name = obj.optString("name", "").trim().take(60)
            if (name.isEmpty()) continue

            val banglaName = obj.optString("banglaName", "").trim().takeIf { it.isNotEmpty() }?.take(60)
            val servingSize = obj.optString("servingSize", "")
                .trim()
                .ifBlank { "1 estimated serving" }
                .take(80)

            val calories = readValidatedDouble(obj, "estimatedCalories", 0.0, MAX_ITEM_CALORIES)
                ?: return Result.failure(FoodScanValidationError.OutOfRangeValue("estimatedCalories"))
            val protein = readValidatedDouble(obj, "proteinGrams", 0.0, MAX_ITEM_PROTEIN)
                ?: return Result.failure(FoodScanValidationError.OutOfRangeValue("proteinGrams"))
            val carbs = readValidatedDouble(obj, "carbsGrams", 0.0, MAX_ITEM_CARBS)
                ?: return Result.failure(FoodScanValidationError.OutOfRangeValue("carbsGrams"))
            val fat = readValidatedDouble(obj, "fatGrams", 0.0, MAX_ITEM_FAT)
                ?: return Result.failure(FoodScanValidationError.OutOfRangeValue("fatGrams"))
            val fiber = readValidatedDouble(obj, "fiberGrams", 0.0, MAX_ITEM_FIBER)
                ?: return Result.failure(FoodScanValidationError.OutOfRangeValue("fiberGrams"))

            val rawMin = if (obj.has("calorieRangeMin") && !obj.isNull("calorieRangeMin")) {
                obj.optDouble("calorieRangeMin", Double.NaN).takeIf { !it.isNaN() && it >= 0.0 && it <= MAX_ITEM_CALORIES }
            } else null
            val rawMax = if (obj.has("calorieRangeMax") && !obj.isNull("calorieRangeMax")) {
                obj.optDouble("calorieRangeMax", Double.NaN).takeIf { !it.isNaN() && it >= 0.0 && it <= MAX_ITEM_CALORIES }
            } else null
            val safeMin = if (rawMin != null && rawMax != null && rawMin > rawMax) rawMax else rawMin
            val safeMax = if (rawMin != null && rawMax != null && rawMax < rawMin) rawMin else rawMax

            val uncertainty = UncertaintyLevel.fromRaw(obj.optString("uncertainty", "MEDIUM"))
            val uncertaintyNote = obj.optString("uncertaintyNote", "")
                .trim()
                .ifBlank { "Approximate portion from image; actual cooking oil and weight may vary." }
                .take(180)
            val isBengaliDish = obj.optBoolean("isBengaliDish", false)

            parsedItems.add(
                ScannedFoodItem(
                    name = name,
                    banglaName = banglaName,
                    servingSize = servingSize,
                    servingMultiplier = 1.0,
                    baseCalories = calories,
                    baseProteinGrams = protein,
                    baseCarbsGrams = carbs,
                    baseFatGrams = fat,
                    baseFiberGrams = fiber,
                    calorieRangeMin = safeMin,
                    calorieRangeMax = safeMax,
                    uncertainty = uncertainty,
                    uncertaintyNote = uncertaintyNote,
                    isBengaliDish = isBengaliDish,
                    isManuallyEdited = false,
                    rejected = false
                )
            )
        }

        if (parsedItems.isEmpty()) {
            return Result.failure(FoodScanValidationError.MissingItems)
        }

        val finalTitle = mealSummaryTitle.ifBlank {
            parsedItems.take(2).joinToString(" & ") { it.name }.take(80)
        }

        return Result.success(
            FoodScanAnalysisResult(
                mealSummaryTitle = finalTitle,
                suggestedMealType = suggestedMealType,
                items = parsedItems,
                overallUncertainty = overallUncertainty,
                overallDisclaimer = overallDisclaimer,
                noFoodDetected = false,
                modelUsed = modelUsed,
                isConfirmedByUser = false
            )
        )
    }

    private fun readValidatedDouble(
        obj: JSONObject,
        key: String,
        min: Double,
        max: Double
    ): Double? {
        if (!obj.has(key) || obj.isNull(key)) return 0.0
        val value = obj.optDouble(key, Double.NaN)
        if (value.isNaN() || value.isInfinite() || value < min || value > max) return null
        return value
    }
}

object FoodScanValidation {
    fun canConfirmMeal(mealTitle: String, items: List<ScannedFoodItem>): Boolean {
        if (mealTitle.trim().isEmpty()) return false
        val active = items.filterNot { it.rejected }
        if (active.isEmpty()) return false
        return active.all { item ->
            item.name.trim().isNotEmpty() &&
                item.servingSize.trim().isNotEmpty() &&
                item.servingMultiplier in 0.1..20.0 &&
                item.estimatedCalories in 0.0..20000.0 &&
                item.estimatedProteinGrams in 0.0..500.0 &&
                item.estimatedCarbsGrams in 0.0..1000.0 &&
                item.estimatedFatGrams in 0.0..500.0 &&
                item.estimatedFiberGrams in 0.0..500.0
        }
    }

    fun buildConfirmationNote(
        items: List<ScannedFoodItem>,
        overallUncertainty: UncertaintyLevel,
        userNote: String? = null
    ): String {
        val active = items.filterNot { it.rejected }
        val editedCount = active.count { it.isManuallyEdited }
        val base = buildString {
            append("AI estimate confirmed by user")
            append(" · ${active.size} item")
            if (active.size != 1) append("s")
            append(" · ${overallUncertainty.name.lowercase()} uncertainty")
            if (editedCount > 0) append(" · $editedCount edited")
            if (!userNote.isNullOrBlank()) {
                append(" · ")
                append(userNote.trim())
            }
        }
        return base.take(200)
    }
}
