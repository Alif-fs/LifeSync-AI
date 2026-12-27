package com.example.data.healthconnect

import com.example.R

enum class HealthConnectMetric(
    val permissionName: String,
    val unitLabel: String,
    val titleRes: Int,
    val reasonRes: Int
) {
    STEPS(
        permissionName = "android.permission.health.READ_STEPS",
        unitLabel = "steps",
        titleRes = R.string.hc_metric_steps,
        reasonRes = R.string.hc_reason_steps
    ),
    SLEEP_SESSIONS(
        permissionName = "android.permission.health.READ_SLEEP",
        unitLabel = "hrs",
        titleRes = R.string.hc_metric_sleep,
        reasonRes = R.string.hc_reason_sleep
    ),
    EXERCISE_SESSIONS(
        permissionName = "android.permission.health.READ_EXERCISE",
        unitLabel = "min",
        titleRes = R.string.hc_metric_exercise,
        reasonRes = R.string.hc_reason_exercise
    ),
    DISTANCE(
        permissionName = "android.permission.health.READ_DISTANCE",
        unitLabel = "km",
        titleRes = R.string.hc_metric_distance,
        reasonRes = R.string.hc_reason_distance
    ),
    ACTIVE_ENERGY(
        permissionName = "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
        unitLabel = "kcal",
        titleRes = R.string.hc_metric_active_energy,
        reasonRes = R.string.hc_reason_active_energy
    )
}

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    UNAVAILABLE,
    UNSUPPORTED_OS
}

enum class RecordOrigin {
    MANUAL,
    HEALTH_CONNECT_IMPORTED
}

enum class MetricReadState {
    AVAILABLE,
    PERMISSION_NEEDED,
    PERMISSION_DENIED,
    NO_RECORDS,
    UNAVAILABLE,
    READ_ERROR
}

data class HealthConnectMetricSnapshot(
    val metric: HealthConnectMetric,
    val state: MetricReadState,
    val latestValueFormatted: String? = null,
    val unit: String = metric.unitLabel,
    val sourceDevice: String? = null,
    val sourceAppPackage: String? = null,
    val timestampMillis: Long? = null,
    val recordCount: Int = 0,
    val errorMessage: String? = null
)

data class UnifiedHealthRecord(
    val id: String,
    val metricType: String,
    val title: String,
    val valueFormatted: String,
    val unit: String,
    val origin: RecordOrigin,
    val sourceDevice: String,
    val sourceAppPackage: String? = null,
    val timestampMillis: Long,
    val endTimestampMillis: Long? = null,
    val note: String? = null,
    val syncStatus: String? = null
)

data class HealthConnectReadBundle(
    val snapshots: Map<HealthConnectMetric, HealthConnectMetricSnapshot>,
    val records: List<UnifiedHealthRecord>
)
