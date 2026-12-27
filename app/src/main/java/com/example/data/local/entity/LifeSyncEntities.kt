package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_metrics")
data class HealthMetricEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val metricType: String,
    val value: Double,
    val secondaryValue: Double? = null,
    val unit: String,
    val note: String? = null,
    val source: String = "PHONE_MANUAL",
    val syncStatus: String = "SYNCED",
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "nutrition_logs")
data class NutritionLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val mealType: String,
    val calories: Double,
    val proteinGrams: Double? = null,
    val carbsGrams: Double? = null,
    val fatGrams: Double? = null,
    val fiberGrams: Double? = null,
    val servingSize: String? = null,
    val waterMl: Double? = null,
    val note: String? = null,
    val syncStatus: String = "SYNCED",
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val activityType: String,
    val durationMinutes: Int,
    val steps: Int? = null,
    val distanceKm: Double? = null,
    val caloriesBurned: Double? = null,
    val source: String = "PHONE_MANUAL",
    val note: String? = null,
    val syncStatus: String = "SYNCED",
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val role: String,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
