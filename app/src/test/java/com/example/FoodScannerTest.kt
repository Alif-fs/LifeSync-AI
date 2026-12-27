package com.example

import com.example.data.foodscanner.FoodScanResponseParser
import com.example.data.foodscanner.FoodScanValidation
import com.example.data.foodscanner.FoodScanValidationError
import com.example.data.foodscanner.UncertaintyLevel
import com.example.data.remote.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoodScannerTest {

    @Test
    fun `parses valid multi-item Bangladeshi meal JSON with fiber and uncertainty`() {
        val rawJson = """
            {
              "noFoodDetected": false,
              "mealSummaryTitle": "Rice, Dal & Hilsa Curry",
              "suggestedMealType": "LUNCH",
              "overallUncertainty": "MEDIUM",
              "overallDisclaimer": "Visual estimate only; cooking oil and exact weight cannot be measured from a photo.",
              "items": [
                {
                  "name": "Steamed White Rice",
                  "banglaName": "সাদা ভাত",
                  "servingSize": "1.5 medium bowls (~240g)",
                  "estimatedCalories": 310,
                  "calorieRangeMin": 260,
                  "calorieRangeMax": 360,
                  "proteinGrams": 6,
                  "carbsGrams": 68,
                  "fatGrams": 1,
                  "fiberGrams": 1.2,
                  "uncertainty": "MEDIUM",
                  "uncertaintyNote": "Bowl depth is partially hidden.",
                  "isBengaliDish": true
                },
                {
                  "name": "Masoor Dal",
                  "banglaName": "মসুর ডাল",
                  "servingSize": "1 small bowl (~150ml)",
                  "estimatedCalories": 140,
                  "calorieRangeMin": 110,
                  "calorieRangeMax": 175,
                  "proteinGrams": 9,
                  "carbsGrams": 20,
                  "fatGrams": 3,
                  "fiberGrams": 5.0,
                  "uncertainty": "LOW",
                  "uncertaintyNote": "Thickness varies with water ratio.",
                  "isBengaliDish": true
                },
                {
                  "name": "Hilsa Fish Curry",
                  "banglaName": "ইলিশ মাছের ঝোল",
                  "servingSize": "1 medium piece",
                  "estimatedCalories": 280,
                  "calorieRangeMin": 220,
                  "calorieRangeMax": 350,
                  "proteinGrams": 20,
                  "carbsGrams": 3,
                  "fatGrams": 21,
                  "fiberGrams": 0.5,
                  "uncertainty": "HIGH",
                  "uncertaintyNote": "Mustard oil amount in gravy is uncertain.",
                  "isBengaliDish": true
                }
              ]
            }
        """.trimIndent()

        val result = FoodScanResponseParser.parse(rawJson, "gemini-4-hydrogen")
        assertTrue(result.isSuccess)
        val analysis = result.getOrThrow()
        assertFalse(analysis.isConfirmedByUser)
        assertFalse(analysis.noFoodDetected)
        assertEquals(MealType.LUNCH, analysis.suggestedMealType)
        assertEquals(3, analysis.items.size)
        assertEquals("সাদা ভাত", analysis.items[0].banglaName)
        assertEquals(UncertaintyLevel.HIGH, analysis.items[2].uncertainty)

        val totals = analysis.computeActiveTotals()
        assertEquals(3, totals.activeItemCount)
        assertEquals(730.0, totals.approximateCalories, 0.01)
        assertEquals(6.7, totals.fiberGrams, 0.01)
        assertEquals(590.0, totals.rangeMinCalories ?: 0.0, 0.01)
        assertEquals(885.0, totals.rangeMaxCalories ?: 0.0, 0.01)
    }

    @Test
    fun `rejects empty response`() {
        val result = FoodScanResponseParser.parse("   ", "gemini-4-hydrogen")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is FoodScanValidationError.EmptyResponse)
    }

    @Test
    fun `rejects malformed JSON`() {
        val result = FoodScanResponseParser.parse("{not valid json", "gemini-4-hydrogen")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is FoodScanValidationError.MalformedJson)
    }

    @Test
    fun `rejects out-of-range nutrition values`() {
        val rawJson = """
            {
              "noFoodDetected": false,
              "mealSummaryTitle": "Invalid Meal",
              "suggestedMealType": "DINNER",
              "overallUncertainty": "LOW",
              "overallDisclaimer": "Estimate",
              "items": [
                {
                  "name": "Rice",
                  "servingSize": "1 bowl",
                  "estimatedCalories": 999999,
                  "proteinGrams": 5,
                  "carbsGrams": 50,
                  "fatGrams": 1,
                  "fiberGrams": 1,
                  "uncertainty": "LOW",
                  "uncertaintyNote": "Test",
                  "isBengaliDish": true
                }
              ]
            }
        """.trimIndent()
        val result = FoodScanResponseParser.parse(rawJson, "gemini-4-hydrogen")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is FoodScanValidationError.OutOfRangeValue)
    }

    @Test
    fun `handles noFoodDetected honestly without inventing items`() {
        val rawJson = """
            {
              "noFoodDetected": true,
              "mealSummaryTitle": "",
              "suggestedMealType": "SNACK",
              "overallUncertainty": "HIGH",
              "overallDisclaimer": "No edible food detected.",
              "items": []
            }
        """.trimIndent()
        val result = FoodScanResponseParser.parse(rawJson, "gemini-4-hydrogen")
        assertTrue(result.isSuccess)
        val analysis = result.getOrThrow()
        assertTrue(analysis.noFoodDetected)
        assertTrue(analysis.items.isEmpty())
    }

    @Test
    fun `swaps inverted calorie range bounds safely`() {
        val rawJson = """
            {
              "noFoodDetected": false,
              "mealSummaryTitle": "Singara",
              "suggestedMealType": "SNACK",
              "overallUncertainty": "MEDIUM",
              "overallDisclaimer": "Estimate",
              "items": [
                {
                  "name": "Singara",
                  "servingSize": "2 pieces",
                  "estimatedCalories": 320,
                  "calorieRangeMin": 400,
                  "calorieRangeMax": 260,
                  "proteinGrams": 6,
                  "carbsGrams": 40,
                  "fatGrams": 16,
                  "fiberGrams": 3,
                  "uncertainty": "MEDIUM",
                  "uncertaintyNote": "Frying oil varies",
                  "isBengaliDish": true
                }
              ]
            }
        """.trimIndent()
        val item = FoodScanResponseParser.parse(rawJson, "gemini-4-hydrogen").getOrThrow().items.first()
        assertEquals(260.0, item.calorieRangeMin ?: 0.0, 0.01)
        assertEquals(400.0, item.calorieRangeMax ?: 0.0, 0.01)
    }

    @Test
    fun `rejecting items excludes them from totals and blocks empty confirmation`() {
        val rawJson = """
            {
              "noFoodDetected": false,
              "mealSummaryTitle": "Khichuri Plate",
              "suggestedMealType": "LUNCH",
              "overallUncertainty": "MEDIUM",
              "overallDisclaimer": "Estimate",
              "items": [
                {
                  "name": "Khichuri",
                  "servingSize": "1 plate",
                  "estimatedCalories": 420,
                  "proteinGrams": 12,
                  "carbsGrams": 68,
                  "fatGrams": 11,
                  "fiberGrams": 5,
                  "uncertainty": "MEDIUM",
                  "uncertaintyNote": "Ghee varies",
                  "isBengaliDish": true
                }
              ]
            }
        """.trimIndent()
        val analysis = FoodScanResponseParser.parse(rawJson, "gemini-4-hydrogen").getOrThrow()
        assertTrue(FoodScanValidation.canConfirmMeal("Khichuri Plate", analysis.items))

        val rejected = analysis.items.map { it.copy(rejected = true) }
        assertFalse(FoodScanValidation.canConfirmMeal("Khichuri Plate", rejected))
        assertEquals(0, analysis.copy(items = rejected).computeActiveTotals().activeItemCount)
        assertNull(analysis.copy(items = rejected).computeActiveTotals().rangeMinCalories)
    }
}
