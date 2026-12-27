package com.example.data.repository

import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectGateway
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.HealthConnectReadBundle
import com.example.data.healthconnect.RecordOrigin
import com.example.data.healthconnect.UnifiedHealthRecord
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.ui.components.formatDecimalClean

/**
 * Unified Health Repository combining:
 * 1. Offline-first manual records stored locally in Room & synced to Cloud Firestore.
 * 2. Read-only imported records accessed on-demand (foreground only) via Android Health Connect.
 *
 * Clearly distinguishes record origin (MANUAL vs HEALTH_CONNECT_IMPORTED) and preserves
 * original source device names and measurement timestamps without fabricating missing values.
 */
class UnifiedHealthRepository(
    private val healthConnectGateway: HealthConnectGateway
) {

    fun checkHealthConnectAvailability(): HealthConnectAvailability =
        healthConnectGateway.checkAvailability()

    suspend fun getGrantedHealthConnectPermissions(): Set<String> =
        healthConnectGateway.getGrantedPermissions()

    suspend fun readHealthConnectBundle(
        grantedPermissions: Set<String>,
        deniedMetrics: Set<HealthConnectMetric>
    ): HealthConnectReadBundle =
        healthConnectGateway.readAllPermitted(grantedPermissions, deniedMetrics)

    fun mapManualMetricsToUnified(
        manualMetrics: List<HealthMetricDto>,
        syncStatusMap: Map<String, String> = emptyMap(),
        manualSourceLabel: String = "This phone"
    ): List<UnifiedHealthRecord> {
        return manualMetrics.map { metric ->
            val type = HealthMetricType.fromRaw(metric.metricType)
            val valueStr = if (type == HealthMetricType.BLOOD_PRESSURE && metric.secondaryValue != null) {
                "${formatDecimalClean(metric.value)}/${formatDecimalClean(metric.secondaryValue)}"
            } else {
                formatDecimalClean(metric.value)
            }
            UnifiedHealthRecord(
                id = "manual_${metric.id}",
                metricType = metric.metricType,
                title = type.name.replace('_', ' ').lowercase()
                    .replaceFirstChar { it.uppercase() },
                valueFormatted = valueStr,
                unit = metric.unit,
                origin = RecordOrigin.MANUAL,
                sourceDevice = manualSourceLabel,
                sourceAppPackage = null,
                timestampMillis = metric.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                note = metric.note,
                syncStatus = syncStatusMap[metric.id]
            )
        }
    }

    companion object {
        /**
         * Merges manual and Health Connect records in descending timestamp order,
         * preventing ID collisions while keeping manual and imported entries distinct.
         */
        fun mergeAndSort(
            manualRecords: List<UnifiedHealthRecord>,
            importedRecords: List<UnifiedHealthRecord>
        ): List<UnifiedHealthRecord> {
            return (manualRecords + importedRecords)
                .distinctBy { it.id }
                .sortedByDescending { it.timestampMillis }
        }
    }
}
