package com.example.wear.data.health

import androidx.health.services.client.data.ExerciseType

data class SupportedExerciseOption(
    val type: ExerciseType,
    val displayName: String,
    val supportsHeartRate: Boolean,
    val supportsCalories: Boolean,
    val supportsDistance: Boolean
)

data class HealthCapabilitiesState(
    val checked: Boolean = false,
    val healthServicesAvailable: Boolean = false,
    val supportsHeartRateMeasure: Boolean = false,
    val supportsDailyStepsPassive: Boolean = false,
    val supportsPassiveHeartRate: Boolean = false,
    val supportsUserActivityState: Boolean = false,
    val supportedExercises: List<SupportedExerciseOption> = emptyList(),
    val hasBodySensorsPermission: Boolean = false,
    val hasActivityRecognitionPermission: Boolean = false,
    val statusNote: String? = null,
    val checkedAtMillis: Long = 0L
)
