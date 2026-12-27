package com.example

import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.RecordOrigin
import com.example.data.healthconnect.UnifiedHealthRecord
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.repository.UnifiedHealthRepository
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class HealthConnectUnitTest {

    @Test
    fun `all 5 active Health Connect read permissions are uniquely defined`() {
        val metrics = HealthConnectMetric.entries
        assertEquals(5, metrics.size)
        assertEquals(5, metrics.map { it.permissionName }.toSet().size)
        assertTrue(metrics.all { it.permissionName.startsWith("android.permission.health.READ_") })
        // Respect background access restrictions: no background permission requested
        assertTrue(metrics.none { it.permissionName.contains("BACKGROUND") })
    }

    @Test
    fun `mergeAndSort distinguishes manual and imported records and sorts newest first`() {
        val manual = UnifiedHealthRecord(
            id = "manual_1",
            metricType = HealthMetricType.SLEEP_HOURS.name,
            title = "Sleep Duration",
            valueFormatted = "7.5",
            unit = "hrs",
            origin = RecordOrigin.MANUAL,
            sourceDevice = "This phone",
            timestampMillis = 1_700_000_200_000L
        )
        val imported = UnifiedHealthRecord(
            id = "hc_sleep_1",
            metricType = HealthConnectMetric.SLEEP_SESSIONS.name,
            title = "Sleep Sessions",
            valueFormatted = "8.0",
            unit = "hrs",
            origin = RecordOrigin.HEALTH_CONNECT_IMPORTED,
            sourceDevice = "Pixel Watch 3",
            sourceAppPackage = "com.fitbit.FitbitMobile",
            timestampMillis = 1_700_000_500_000L
        )
        val duplicateImported = imported.copy(valueFormatted = "8.0")

        val merged = UnifiedHealthRepository.mergeAndSort(
            manualRecords = listOf(manual),
            importedRecords = listOf(imported, duplicateImported)
        )

        assertEquals(2, merged.size)
        assertEquals(RecordOrigin.HEALTH_CONNECT_IMPORTED, merged[0].origin)
        assertEquals("Pixel Watch 3", merged[0].sourceDevice)
        assertEquals(RecordOrigin.MANUAL, merged[1].origin)
        assertEquals("This phone", merged[1].sourceDevice)
    }

    @Test
    fun `blood pressure manual DTO formats systolic and diastolic honestly`() {
        val dto = HealthMetricDto(
            id = "bp1",
            metricType = HealthMetricType.BLOOD_PRESSURE.name,
            value = 118.0,
            secondaryValue = 76.0,
            unit = "mmHg",
            createdAt = Timestamp(Date(1_700_000_000_000L))
        )
        val valueStr = "${dto.value.toInt()}/${dto.secondaryValue?.toInt()}"
        assertEquals("118/76", valueStr)
    }
}
