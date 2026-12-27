package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HealthMetricType(val unitLabel: String) {
    @Deprecated("Removed from active UI; retained for legacy record compatibility")
    HEART_RATE("bpm"),
    @Deprecated("Removed from active UI; retained for legacy record compatibility")
    SPO2("%"),
    SLEEP_HOURS("hrs"),
    BLOOD_PRESSURE("mmHg"),
    WEIGHT_KG("kg");

    companion object {
        val activeTypes: List<HealthMetricType> = listOf(
            SLEEP_HOURS,
            BLOOD_PRESSURE,
            WEIGHT_KG
        )

        fun fromRaw(raw: String?): HealthMetricType =
            entries.firstOrNull { it.name == raw } ?: SLEEP_HOURS

        fun isRemoved(raw: String?): Boolean =
            raw == HEART_RATE.name || raw == SPO2.name
    }
}

enum class MealType {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK,
    WATER;

    companion object {
        fun fromRaw(raw: String?): MealType =
            entries.firstOrNull { it.name == raw } ?: BREAKFAST
    }
}

enum class ActivityType {
    WALKING,
    RUNNING,
    CYCLING,
    STRENGTH,
    YOGA,
    OTHER;

    companion object {
        fun fromRaw(raw: String?): ActivityType =
            entries.firstOrNull { it.name == raw } ?: WALKING
    }
}

enum class DataSource {
    PHONE_MANUAL,
    WEAR_OS,
    HEALTH_CONNECT;

    companion object {
        fun fromRaw(raw: String?): DataSource =
            entries.firstOrNull { it.name == raw } ?: PHONE_MANUAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "en",
    val themeMode: String = "DARK",
    val unitSystem: String = "METRIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HealthMetricDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val metricType: String = HealthMetricType.SLEEP_HOURS.name,
    val value: Double = 0.0,
    val secondaryValue: Double? = null,
    val unit: String = "hrs",
    val note: String? = null,
    val source: String = DataSource.PHONE_MANUAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NutritionLogDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val calories: Double = 0.0,
    val proteinGrams: Double? = null,
    val carbsGrams: Double? = null,
    val fatGrams: Double? = null,
    val fiberGrams: Double? = null,
    val servingSize: String? = null,
    val waterMl: Double? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLogDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val activityType: String = ActivityType.WALKING.name,
    val durationMinutes: Int = 0,
    val steps: Int? = null,
    val distanceKm: Double? = null,
    val caloriesBurned: Double? = null,
    val source: String = DataSource.PHONE_MANUAL.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
