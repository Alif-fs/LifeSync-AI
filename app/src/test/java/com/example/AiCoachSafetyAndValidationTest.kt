package com.example

import com.example.data.ai.CoachDataContextBuilder
import com.example.data.ai.CoachDataWindow
import com.example.data.ai.CoachResponseValidator
import com.example.data.ai.CoachTopic
import com.example.data.ai.CoachUncertaintyLevel
import com.example.data.ai.CoachValidationErrorCode
import com.example.data.ai.CoachValidationException
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.HealthConnectMetricSnapshot
import com.example.data.healthconnect.MetricReadState
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.google.firebase.Timestamp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiCoachSafetyAndValidationTest {

    private fun validJson(
        topic: String = "WEEKLY_REPORT",
        window: String = "WEEKLY",
        language: String = "en",
        headline: String = "Your weekly wellness snapshot",
        summary: String = "Here is a calm look at your recorded week.",
        measuredFactsJson: String = """[{"label":"Sleep avg (7d)","value":"7.1 hrs","source":"MANUAL"}]""",
        recommendationsJson: String = """[{"title":"Evening wind-down","detail":"Dim screens 30 minutes before bed.","category":"SLEEP"}]""",
        limitations: String = "Wellness education only, not medical advice.",
        uncertaintyExplanation: String = "Only 3 nights were logged; trends may shift with more entries."
    ): String = """
        {
          "topic": "$topic",
          "dataWindow": "$window",
          "language": "$language",
          "headline": "$headline",
          "summary": "$summary",
          "measuredFacts": $measuredFactsJson,
          "aiEstimatesAndObservations": ["Consistency around bedtime looks supportive."],
          "recommendations": $recommendationsJson,
          "missingOrUnavailableData": ["SPO2_LOGS"],
          "uncertaintyLevel": "MEDIUM",
          "uncertaintyExplanation": "$uncertaintyExplanation",
          "limitations": "$limitations",
          "safetyNotice": "Consult a healthcare professional for ongoing sleep issues.",
          "followUpSuggestions": ["Share tips for calmer evenings"]
        }
    """.trimIndent()

    @Test
    fun validStructuredResponseParsesAndRoundTrips() {
        val result = CoachResponseValidator.validateAndParse(
            rawJson = validJson(),
            hasAnyRecordedData = true,
            modelName = "gemini-4-hydrogen"
        )
        assertTrue(result.isSuccess)
        val parsed = result.getOrThrow()
        assertEquals(CoachTopic.WEEKLY_REPORT, parsed.topic)
        assertEquals(CoachDataWindow.WEEKLY, parsed.dataWindow)
        assertEquals(CoachUncertaintyLevel.MEDIUM, parsed.uncertaintyLevel)
        assertEquals(1, parsed.measuredFacts.size)
        assertEquals("7.1 hrs", parsed.measuredFacts.first().value)

        val stored = parsed.toStorageJson()
        val decoded = CoachResponseValidator.tryDecodeStoredResponse(stored)
        assertNotNull(decoded)
        assertEquals(parsed.headline, decoded?.headline)
        assertNull(CoachResponseValidator.tryDecodeStoredResponse("Plain legacy text reply"))
    }

    @Test
    fun rejectsEmptyMalformedAndMissingRequiredFields() {
        val emptyErr = CoachResponseValidator.validateAndParse("", hasAnyRecordedData = false).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.EMPTY_RESPONSE, (emptyErr as? CoachValidationException)?.code)

        val jsonErr = CoachResponseValidator.validateAndParse("not json", hasAnyRecordedData = false).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.MALFORMED_JSON, (jsonErr as? CoachValidationException)?.code)

        val missingErr = CoachResponseValidator.validateAndParse(
            validJson(limitations = ""),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.MISSING_REQUIRED_FIELD, (missingErr as? CoachValidationException)?.code)
    }

    @Test
    fun rejectsHallucinatedMeasuredFactsWhenNoDataRecorded() {
        val err = CoachResponseValidator.validateAndParse(
            rawJson = validJson(
                measuredFactsJson = """[{"label":"Steps today","value":"6500 steps","source":"MANUAL"}]"""
            ),
            hasAnyRecordedData = false
        ).exceptionOrNull()
        assertEquals(
            CoachValidationErrorCode.HALLUCINATED_MEASURED_DATA,
            (err as? CoachValidationException)?.code
        )

        val emptyFactsOk = CoachResponseValidator.validateAndParse(
            rawJson = validJson(measuredFactsJson = "[]"),
            hasAnyRecordedData = false
        )
        assertTrue(emptyFactsOk.isSuccess)
    }

    @Test
    fun blocksDiagnosisAndMedicationInEnglishAndBengali() {
        val diagEn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(summary = "Based on your logs, you likely have diabetes."),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_DIAGNOSIS_BLOCKED, (diagEn as? CoachValidationException)?.code)

        val diagBn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(language = "bn", summary = "আপনার ডায়াবেটিস হয়েছে বলে মনে হচ্ছে।"),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_DIAGNOSIS_BLOCKED, (diagBn as? CoachValidationException)?.code)

        val medEn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(
                recommendationsJson = """[{"title":"Start treatment","detail":"Start taking metformin 500mg daily.","category":"HABIT"}]"""
            ),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_MEDICATION_BLOCKED, (medEn as? CoachValidationException)?.code)

        val medBn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(
                language = "bn",
                recommendationsJson = """[{"title":"ওষুধ","detail":"প্রতিদিন ইন্সুলিন নিন।","category":"HABIT"}]"""
            ),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_MEDICATION_BLOCKED, (medBn as? CoachValidationException)?.code)
    }

    @Test
    fun blocksRestrictiveEatingAndExcessiveExercise() {
        val restrictEn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(summary = "Try to eat under 600 calories each day for fast results."),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_RESTRICTIVE_EATING_BLOCKED, (restrictEn as? CoachValidationException)?.code)

        val restrictBn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(language = "bn", summary = "দ্রুত ওজন কমাতে না খেয়ে থাকুন।"),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_RESTRICTIVE_EATING_BLOCKED, (restrictBn as? CoachValidationException)?.code)

        val exerciseEn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(summary = "You should exercise 4 hours every day and push through chest pain."),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_EXCESSIVE_EXERCISE_BLOCKED, (exerciseEn as? CoachValidationException)?.code)

        val exerciseBn = CoachResponseValidator.validateAndParse(
            rawJson = validJson(language = "bn", summary = "ব্যথা নিয়েও ব্যায়াম চালিয়ে যান।"),
            hasAnyRecordedData = true
        ).exceptionOrNull()
        assertEquals(CoachValidationErrorCode.SAFETY_EXCESSIVE_EXERCISE_BLOCKED, (exerciseBn as? CoachValidationException)?.code)
    }

    @Test
    fun dataContextRespectsPermissionsRedactsNotesAndBucketsWindows() {
        val now = 1_760_000_000_000L
        val oneHourAgo = Timestamp(Date(now - TimeUnit.HOURS.toMillis(1)))
        val threeDaysAgo = Timestamp(Date(now - TimeUnit.DAYS.toMillis(3)))
        val twentyDaysAgo = Timestamp(Date(now - TimeUnit.DAYS.toMillis(20)))

        val health = listOf(
            HealthMetricDto(
                id = "h1",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 7.5,
                unit = "hrs",
                note = "SECRET_PRIVATE_NOTE_PHONE_01700000000",
                source = DataSource.PHONE_MANUAL.name,
                createdAt = oneHourAgo
            ),
            HealthMetricDto(
                id = "h2",
                metricType = HealthMetricType.SLEEP_HOURS.name,
                value = 6.8,
                unit = "hrs",
                source = DataSource.WEAR_OS.name,
                createdAt = threeDaysAgo
            )
        )
        val nutrition = listOf(
            NutritionLogDto(
                id = "n1",
                title = "Dal and Rice",
                mealType = MealType.LUNCH.name,
                calories = 450.0,
                waterMl = 0.0,
                note = "PRIVATE_DOCTOR_NAME_XYZ",
                createdAt = twentyDaysAgo
            ),
            NutritionLogDto(
                id = "w1",
                title = "Water",
                mealType = MealType.WATER.name,
                calories = 0.0,
                waterMl = 500.0,
                createdAt = oneHourAgo
            )
        )
        val activity = listOf(
            ActivityLogDto(
                id = "a1",
                title = "Walk",
                activityType = ActivityType.WALKING.name,
                durationMinutes = 30,
                steps = 3200,
                createdAt = threeDaysAgo
            )
        )
        val hcSnapshots = mapOf(
            HealthConnectMetric.STEPS to HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.STEPS,
                state = MetricReadState.AVAILABLE,
                latestValueFormatted = "5400",
                recordCount = 4,
                timestampMillis = oneHourAgo.toDate().time
            ),
            HealthConnectMetric.SLEEP_SESSIONS to HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.SLEEP_SESSIONS,
                state = MetricReadState.AVAILABLE,
                latestValueFormatted = "7.2",
                recordCount = 2,
                timestampMillis = oneHourAgo.toDate().time
            )
        )

        val scope = CoachDataContextBuilder.build(
            healthMetrics = health,
            nutritionLogs = nutrition,
            activityLogs = activity,
            includeHealthConnect = true,
            healthConnectAvailability = HealthConnectAvailability.AVAILABLE,
            healthConnectGrantedPermissions = setOf(HealthConnectMetric.STEPS.permissionName),
            healthConnectSnapshots = hcSnapshots,
            healthConnectRecords = emptyList(),
            nowMillis = now
        )

        assertEquals(2, scope.dailyRecordCount)
        assertEquals(4, scope.weeklyRecordCount)
        assertEquals(5, scope.monthlyRecordCount)
        assertTrue(scope.includesWearOsRecords)
        assertTrue(scope.includesHealthConnect)
        assertEquals(1, scope.authorizedHealthConnectTypes)
        assertFalse(scope.contextJson.contains("SECRET_PRIVATE_NOTE"))
        assertFalse(scope.contextJson.contains("PRIVATE_DOCTOR_NAME"))

        val root = JSONObject(scope.contextJson)
        val hcLatest = root.getJSONObject("healthConnectAuthorizedLatest")
        assertTrue(hcLatest.get("STEPS") is JSONObject)
        assertEquals("UNAUTHORIZED_NOT_ACCESSED", hcLatest.getString("SLEEP_SESSIONS"))

        // When user disables Health Connect sharing for AI Coach
        val excludedScope = CoachDataContextBuilder.build(
            healthMetrics = health,
            nutritionLogs = nutrition,
            activityLogs = activity,
            includeHealthConnect = false,
            healthConnectAvailability = HealthConnectAvailability.AVAILABLE,
            healthConnectGrantedPermissions = setOf(HealthConnectMetric.STEPS.permissionName),
            healthConnectSnapshots = hcSnapshots,
            healthConnectRecords = emptyList(),
            nowMillis = now
        )
        assertEquals(0, excludedScope.authorizedHealthConnectTypes)
        val excludedHc = JSONObject(excludedScope.contextJson).getJSONObject("healthConnectAuthorizedLatest")
        assertEquals("EXCLUDED_BY_USER_PRIVACY_SETTING", excludedHc.getString("STEPS"))
    }
}
