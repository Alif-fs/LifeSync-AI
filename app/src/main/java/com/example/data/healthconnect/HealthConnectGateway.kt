package com.example.data.healthconnect

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.RemoteException
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.RequiresApi
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Gateway to the official Android Health Connect SDK.
 * - Guards all SDK calls behind API 26+ (Android 8+) so minSdk 24 builds cleanly.
 * - Reads records in the foreground ONLY (respects Android background access restrictions).
 * - Never invents missing measurements; reports empty, denied, and unavailable states honestly.
 */
class HealthConnectGateway(private val context: Context) {

    fun checkAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.UNSUPPORTED_OS
        }
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun getOrNullClient(): HealthConnectClient? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return if (checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
        } else {
            null
        }
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getOrNullClient() ?: return emptySet()
        return try {
            client.permissionController.getGrantedPermissions()
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun readAllPermitted(
        grantedPermissions: Set<String>,
        deniedMetrics: Set<HealthConnectMetric>
    ): HealthConnectReadBundle {
        val availability = checkAvailability()
        if (availability != HealthConnectAvailability.AVAILABLE) {
            val unavailableMap = HealthConnectMetric.entries.associateWith { metric ->
                HealthConnectMetricSnapshot(metric = metric, state = MetricReadState.UNAVAILABLE)
            }
            return HealthConnectReadBundle(snapshots = unavailableMap, records = emptyList())
        }

        val client = getOrNullClient() ?: run {
            val unavailableMap = HealthConnectMetric.entries.associateWith { metric ->
                HealthConnectMetricSnapshot(metric = metric, state = MetricReadState.UNAVAILABLE)
            }
            return HealthConnectReadBundle(snapshots = unavailableMap, records = emptyList())
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val unsupportedMap = HealthConnectMetric.entries.associateWith { metric ->
                HealthConnectMetricSnapshot(metric = metric, state = MetricReadState.UNAVAILABLE)
            }
            return HealthConnectReadBundle(snapshots = unsupportedMap, records = emptyList())
        }

        val snapshots = mutableMapOf<HealthConnectMetric, HealthConnectMetricSnapshot>()
        val importedRecords = mutableListOf<UnifiedHealthRecord>()

        val endTime = Instant.now()
        val startTime30d = endTime.minus(Duration.ofDays(30))
        val startOfToday = LocalDate.now(ZoneId.systemDefault())
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()

        for (metric in HealthConnectMetric.entries) {
            val isGranted = grantedPermissions.contains(metric.permissionName)
            if (!isGranted) {
                snapshots[metric] = HealthConnectMetricSnapshot(
                    metric = metric,
                    state = if (metric in deniedMetrics) {
                        MetricReadState.PERMISSION_DENIED
                    } else {
                        MetricReadState.PERMISSION_NEEDED
                    }
                )
                continue
            }

            try {
                when (metric) {
                    HealthConnectMetric.STEPS -> readSteps(
                        client, startOfToday, startTime30d, endTime, snapshots, importedRecords
                    )
                    HealthConnectMetric.SLEEP_SESSIONS -> readSleepSessions(
                        client, startTime30d, endTime, snapshots, importedRecords
                    )
                    HealthConnectMetric.EXERCISE_SESSIONS -> readExerciseSessions(
                        client, startTime30d, endTime, snapshots, importedRecords
                    )
                    HealthConnectMetric.DISTANCE -> readDistance(
                        client, startOfToday, startTime30d, endTime, snapshots, importedRecords
                    )
                    HealthConnectMetric.ACTIVE_ENERGY -> readActiveEnergy(
                        client, startOfToday, startTime30d, endTime, snapshots, importedRecords
                    )
                }
            } catch (_: SecurityException) {
                snapshots[metric] = HealthConnectMetricSnapshot(
                    metric = metric,
                    state = MetricReadState.PERMISSION_DENIED
                )
            } catch (e: IOException) {
                snapshots[metric] = HealthConnectMetricSnapshot(
                    metric = metric,
                    state = MetricReadState.READ_ERROR,
                    errorMessage = e.localizedMessage
                )
            } catch (e: RemoteException) {
                snapshots[metric] = HealthConnectMetricSnapshot(
                    metric = metric,
                    state = MetricReadState.READ_ERROR,
                    errorMessage = e.localizedMessage
                )
            } catch (e: IllegalStateException) {
                snapshots[metric] = HealthConnectMetricSnapshot(
                    metric = metric,
                    state = MetricReadState.READ_ERROR,
                    errorMessage = e.localizedMessage
                )
            }
        }

        return HealthConnectReadBundle(
            snapshots = snapshots,
            records = importedRecords.sortedByDescending { it.timestampMillis }
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readSteps(
        client: HealthConnectClient,
        startOfToday: Instant,
        startTime30d: Instant,
        endTime: Instant,
        snapshots: MutableMap<HealthConnectMetric, HealthConnectMetricSnapshot>,
        out: MutableList<UnifiedHealthRecord>
    ) {
        // Use aggregate() for today's total steps to prevent double-counting across connected apps
        val aggregated = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startOfToday, endTime)
            )
        )
        val todayTotal = aggregated[StepsRecord.COUNT_TOTAL]

        val rawRecords = mutableListOf<StepsRecord>()
        var pageToken: String? = null
        var pages = 0
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startTime30d, endTime),
                    pageToken = pageToken
                )
            )
            rawRecords += response.records
            pageToken = response.pageToken
            pages++
        } while (!pageToken.isNullOrEmpty() && pages < MAX_PAGES)

        if (rawRecords.isEmpty() && (todayTotal == null || todayTotal == 0L)) {
            snapshots[HealthConnectMetric.STEPS] = HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.STEPS,
                state = MetricReadState.NO_RECORDS
            )
            return
        }

        val latest = rawRecords.maxByOrNull { it.endTime }
        val (sourceDevice, sourcePkg) = latest?.metadata.resolveSource()
        val displayValue = if (todayTotal != null && todayTotal > 0L) {
            todayTotal.toString()
        } else {
            latest?.count?.toString()
        }

        snapshots[HealthConnectMetric.STEPS] = HealthConnectMetricSnapshot(
            metric = HealthConnectMetric.STEPS,
            state = MetricReadState.AVAILABLE,
            latestValueFormatted = displayValue,
            sourceDevice = sourceDevice,
            sourceAppPackage = sourcePkg,
            timestampMillis = latest?.endTime?.toEpochMilli(),
            recordCount = rawRecords.size
        )

        rawRecords.sortedByDescending { it.endTime }.take(MAX_RECORDS_PER_TYPE).forEach { rec ->
            val (dev, pkg) = rec.metadata.resolveSource()
            out += UnifiedHealthRecord(
                id = "hc_steps_${rec.metadata.id}",
                metricType = HealthConnectMetric.STEPS.name,
                title = "Steps",
                valueFormatted = rec.count.toString(),
                unit = "steps",
                origin = RecordOrigin.HEALTH_CONNECT_IMPORTED,
                sourceDevice = dev,
                sourceAppPackage = pkg,
                timestampMillis = rec.startTime.toEpochMilli(),
                endTimestampMillis = rec.endTime.toEpochMilli()
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readSleepSessions(
        client: HealthConnectClient,
        startTime30d: Instant,
        endTime: Instant,
        snapshots: MutableMap<HealthConnectMetric, HealthConnectMetricSnapshot>,
        out: MutableList<UnifiedHealthRecord>
    ) {
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime30d, endTime)
            )
        )
        val sorted = response.records.sortedByDescending { it.endTime }
        if (sorted.isEmpty()) {
            snapshots[HealthConnectMetric.SLEEP_SESSIONS] = HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.SLEEP_SESSIONS,
                state = MetricReadState.NO_RECORDS
            )
            return
        }

        val latest = sorted.first()
        val latestHours = Duration.between(latest.startTime, latest.endTime).toMinutes() / 60.0
        val (dev, pkg) = latest.metadata.resolveSource()
        snapshots[HealthConnectMetric.SLEEP_SESSIONS] = HealthConnectMetricSnapshot(
            metric = HealthConnectMetric.SLEEP_SESSIONS,
            state = MetricReadState.AVAILABLE,
            latestValueFormatted = String.format(Locale.US, "%.1f", latestHours),
            sourceDevice = dev,
            sourceAppPackage = pkg,
            timestampMillis = latest.endTime.toEpochMilli(),
            recordCount = sorted.size
        )

        sorted.take(MAX_RECORDS_PER_TYPE).forEach { rec ->
            val hours = Duration.between(rec.startTime, rec.endTime).toMinutes() / 60.0
            val (rDev, rPkg) = rec.metadata.resolveSource()
            out += UnifiedHealthRecord(
                id = "hc_sleep_${rec.metadata.id}",
                metricType = HealthConnectMetric.SLEEP_SESSIONS.name,
                title = rec.title?.takeIf { it.isNotBlank() } ?: "Sleep Session",
                valueFormatted = String.format(Locale.US, "%.1f", hours),
                unit = "hrs",
                origin = RecordOrigin.HEALTH_CONNECT_IMPORTED,
                sourceDevice = rDev,
                sourceAppPackage = rPkg,
                timestampMillis = rec.startTime.toEpochMilli(),
                endTimestampMillis = rec.endTime.toEpochMilli(),
                note = rec.notes
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readExerciseSessions(
        client: HealthConnectClient,
        startTime30d: Instant,
        endTime: Instant,
        snapshots: MutableMap<HealthConnectMetric, HealthConnectMetricSnapshot>,
        out: MutableList<UnifiedHealthRecord>
    ) {
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = ExerciseSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime30d, endTime)
            )
        )
        val sorted = response.records.sortedByDescending { it.endTime }
        if (sorted.isEmpty()) {
            snapshots[HealthConnectMetric.EXERCISE_SESSIONS] = HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.EXERCISE_SESSIONS,
                state = MetricReadState.NO_RECORDS
            )
            return
        }

        val latest = sorted.first()
        val latestMin = Duration.between(latest.startTime, latest.endTime).toMinutes().coerceAtLeast(1)
        val (dev, pkg) = latest.metadata.resolveSource()
        snapshots[HealthConnectMetric.EXERCISE_SESSIONS] = HealthConnectMetricSnapshot(
            metric = HealthConnectMetric.EXERCISE_SESSIONS,
            state = MetricReadState.AVAILABLE,
            latestValueFormatted = latestMin.toString(),
            sourceDevice = dev,
            sourceAppPackage = pkg,
            timestampMillis = latest.endTime.toEpochMilli(),
            recordCount = sorted.size
        )

        sorted.take(MAX_RECORDS_PER_TYPE).forEach { rec ->
            val minutes = Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(1)
            val (rDev, rPkg) = rec.metadata.resolveSource()
            out += UnifiedHealthRecord(
                id = "hc_exercise_${rec.metadata.id}",
                metricType = HealthConnectMetric.EXERCISE_SESSIONS.name,
                title = rec.title?.takeIf { it.isNotBlank() } ?: "Exercise Session",
                valueFormatted = minutes.toString(),
                unit = "min",
                origin = RecordOrigin.HEALTH_CONNECT_IMPORTED,
                sourceDevice = rDev,
                sourceAppPackage = rPkg,
                timestampMillis = rec.startTime.toEpochMilli(),
                endTimestampMillis = rec.endTime.toEpochMilli(),
                note = rec.notes
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readDistance(
        client: HealthConnectClient,
        startOfToday: Instant,
        startTime30d: Instant,
        endTime: Instant,
        snapshots: MutableMap<HealthConnectMetric, HealthConnectMetricSnapshot>,
        out: MutableList<UnifiedHealthRecord>
    ) {
        val aggregated = client.aggregate(
            AggregateRequest(
                metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startOfToday, endTime)
            )
        )
        val todayMeters = aggregated[DistanceRecord.DISTANCE_TOTAL]?.inMeters

        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = DistanceRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime30d, endTime)
            )
        )
        val sorted = response.records.sortedByDescending { it.endTime }
        if (sorted.isEmpty() && (todayMeters == null || todayMeters <= 0.0)) {
            snapshots[HealthConnectMetric.DISTANCE] = HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.DISTANCE,
                state = MetricReadState.NO_RECORDS
            )
            return
        }

        val latest = sorted.firstOrNull()
        val (dev, pkg) = latest?.metadata.resolveSource()
        val km = if (todayMeters != null && todayMeters > 0.0) {
            todayMeters / 1000.0
        } else {
            (latest?.distance?.inKilometers ?: 0.0)
        }

        snapshots[HealthConnectMetric.DISTANCE] = HealthConnectMetricSnapshot(
            metric = HealthConnectMetric.DISTANCE,
            state = MetricReadState.AVAILABLE,
            latestValueFormatted = String.format(Locale.US, "%.2f", km),
            sourceDevice = dev,
            sourceAppPackage = pkg,
            timestampMillis = latest?.endTime?.toEpochMilli(),
            recordCount = sorted.size
        )

        sorted.take(MAX_RECORDS_PER_TYPE).forEach { rec ->
            val (rDev, rPkg) = rec.metadata.resolveSource()
            out += UnifiedHealthRecord(
                id = "hc_dist_${rec.metadata.id}",
                metricType = HealthConnectMetric.DISTANCE.name,
                title = "Distance",
                valueFormatted = String.format(Locale.US, "%.2f", rec.distance.inKilometers),
                unit = "km",
                origin = RecordOrigin.HEALTH_CONNECT_IMPORTED,
                sourceDevice = rDev,
                sourceAppPackage = rPkg,
                timestampMillis = rec.startTime.toEpochMilli(),
                endTimestampMillis = rec.endTime.toEpochMilli()
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun readActiveEnergy(
        client: HealthConnectClient,
        startOfToday: Instant,
        startTime30d: Instant,
        endTime: Instant,
        snapshots: MutableMap<HealthConnectMetric, HealthConnectMetricSnapshot>,
        out: MutableList<UnifiedHealthRecord>
    ) {
        val aggregated = client.aggregate(
            AggregateRequest(
                metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startOfToday, endTime)
            )
        )
        val todayKcal = aggregated[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories

        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = ActiveCaloriesBurnedRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime30d, endTime)
            )
        )
        val sorted = response.records.sortedByDescending { it.endTime }
        if (sorted.isEmpty() && (todayKcal == null || todayKcal <= 0.0)) {
            snapshots[HealthConnectMetric.ACTIVE_ENERGY] = HealthConnectMetricSnapshot(
                metric = HealthConnectMetric.ACTIVE_ENERGY,
                state = MetricReadState.NO_RECORDS
            )
            return
        }

        val latest = sorted.firstOrNull()
        val (dev, pkg) = latest?.metadata.resolveSource()
        val kcal = if (todayKcal != null && todayKcal > 0.0) {
            todayKcal
        } else {
            latest?.energy?.inKilocalories ?: 0.0
        }

        snapshots[HealthConnectMetric.ACTIVE_ENERGY] = HealthConnectMetricSnapshot(
            metric = HealthConnectMetric.ACTIVE_ENERGY,
            state = MetricReadState.AVAILABLE,
            latestValueFormatted = String.format(Locale.US, "%.0f", kcal),
            sourceDevice = dev,
            sourceAppPackage = pkg,
            timestampMillis = latest?.endTime?.toEpochMilli(),
            recordCount = sorted.size
        )

        sorted.take(MAX_RECORDS_PER_TYPE).forEach { rec ->
            val (rDev, rPkg) = rec.metadata.resolveSource()
            out += UnifiedHealthRecord(
                id = "hc_energy_${rec.metadata.id}",
                metricType = HealthConnectMetric.ACTIVE_ENERGY.name,
                title = "Active Energy",
                valueFormatted = String.format(Locale.US, "%.0f", rec.energy.inKilocalories),
                unit = "kcal",
                origin = RecordOrigin.HEALTH_CONNECT_IMPORTED,
                sourceDevice = rDev,
                sourceAppPackage = rPkg,
                timestampMillis = rec.startTime.toEpochMilli(),
                endTimestampMillis = rec.endTime.toEpochMilli()
            )
        }
    }

    private fun Metadata?.resolveSource(): Pair<String, String?> {
        if (this == null) return "Unknown source" to null
        val pkg = dataOrigin.packageName.takeIf { it.isNotBlank() }
        val manufacturer = device?.manufacturer?.trim().orEmpty()
        val model = device?.model?.trim().orEmpty()
        val deviceName = listOf(manufacturer, model).filter { it.isNotBlank() }.joinToString(" ")
        val resolved = deviceName.ifBlank {
            pkg?.substringAfterLast('.')?.replaceFirstChar { it.uppercase() } ?: "Connected app"
        }
        return resolved to pkg
    }

    fun buildManagePermissionsIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").apply {
                putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
            }
        }
        return Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
    }

    fun buildPlayStoreIntent(): Intent {
        val uriString = "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
            setPackage("com.android.vending")
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
        }
    }

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"
        private const val MAX_PAGES = 3
        private const val MAX_RECORDS_PER_TYPE = 25

        fun createRequestPermissionContract(): ActivityResultContract<Set<String>, Set<String>> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PermissionController.createRequestPermissionResultContract(PROVIDER_PACKAGE_NAME)
            } else {
                object : ActivityResultContract<Set<String>, Set<String>>() {
                    override fun createIntent(context: Context, input: Set<String>): Intent =
                        Intent()

                    override fun parseResult(resultCode: Int, intent: Intent?): Set<String> =
                        if (resultCode == Activity.RESULT_OK) emptySet() else emptySet()
                }
            }
        }
    }
}
