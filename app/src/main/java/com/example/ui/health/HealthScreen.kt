package com.example.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.UnifiedHealthRecord
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.sleep.SleepTrackerEngine
import com.example.ui.components.BiometricCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingPanel
import com.example.ui.components.MetricValueText
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncStateBadge
import com.example.ui.components.formatDecimalClean
import com.example.ui.components.formatTimestampShort
import com.example.viewmodel.DataUiState
import com.example.viewmodel.HealthConnectUiState
import java.util.Locale

@Composable
fun HealthScreen(
    state: DataUiState<List<HealthMetricDto>>,
    showAddDialog: Boolean,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddMeasurement: (HealthMetricType, Double, Double?, String?, Long) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    sleepGoalHours: Double = 8.0,
    activeSleepStartMillis: Long = 0L,
    onSleepGoalChange: (Float) -> Unit = {},
    onStartSleepTimer: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    activeLocale: Locale = Locale.getDefault(),
    syncStatusMap: Map<String, String> = emptyMap(),
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    onOpenHealthConnect: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Filter out removed Heart Rate and Oxygen records from active display while keeping legacy DB intact
    val metrics = remember(state) {
        (state as? DataUiState.Success)?.data.orEmpty()
            .filterNot { HealthMetricType.isRemoved(it.metricType) }
    }
    val sleepInsights = remember(metrics, sleepGoalHours, activeLocale) {
        SleepTrackerEngine.buildInsights(
            healthMetrics = metrics,
            goalHours = sleepGoalHours,
            locale = activeLocale
        )
    }
    val sleepById = remember(sleepInsights) {
        sleepInsights.recentEntries.associateBy { it.dto.id }
    }

    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepDialogBedMin by remember { mutableIntStateOf(23 * 60) }
    var sleepDialogWakeMin by remember { mutableIntStateOf(7 * 60) }
    var sleepDialogFromTimer by remember { mutableStateOf(false) }
    var preselectedMetricType by remember { mutableStateOf(HealthMetricType.BLOOD_PRESSURE) }

    val otherActiveTypes = remember {
        HealthMetricType.activeTypes.filter { it != HealthMetricType.SLEEP_HOURS }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.health_title),
                subtitle = stringResource(R.string.health_subtitle)
            )
        }

        // Dedicated Advanced Sleep Tracker Hero Card (live timer + goal + quick log)
        item {
            SleepTrackerHeroCard(
                insights = sleepInsights,
                activeSleepStartMillis = activeSleepStartMillis,
                onStartSleepTimer = onStartSleepTimer,
                onCancelSleepTimer = onCancelSleepTimer,
                onWakeAndLog = { startMillis, endMillis ->
                    sleepDialogBedMin = SleepTrackerEngine.minutesOfDayFromMillis(startMillis)
                    sleepDialogWakeMin = SleepTrackerEngine.minutesOfDayFromMillis(endMillis)
                    sleepDialogFromTimer = true
                    showSleepDialog = true
                },
                onOpenManualLog = {
                    sleepDialogBedMin = 23 * 60
                    sleepDialogWakeMin = 7 * 60
                    sleepDialogFromTimer = false
                    showSleepDialog = true
                },
                onChangeGoal = onSleepGoalChange
            )
        }

        // 7-Day Sleep Insights Bar Chart & Metrics
        item {
            SleepInsightsCard(insights = sleepInsights)
        }

        // Remaining Active Health Metrics (Blood Pressure & Body Weight)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.sleep_other_metrics_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    otherActiveTypes.forEach { type ->
                        val latest = metrics.firstOrNull { HealthMetricType.fromRaw(it.metricType) == type }
                        BiometricCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    preselectedMetricType = type
                                    onOpenAddDialog()
                                }
                                .testTag("health_card_${type.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = type.icon(),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(type.labelRes()),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                val formatted = when {
                                    latest == null -> stringResource(R.string.common_no_data_dash)
                                    type == HealthMetricType.BLOOD_PRESSURE && latest.secondaryValue != null ->
                                        "${formatDecimalClean(latest.value)}/${formatDecimalClean(latest.secondaryValue)}"
                                    else -> formatDecimalClean(latest.value)
                                }
                                MetricValueText(
                                    value = formatted,
                                    unit = if (latest != null) type.unitLabel else null
                                )
                                Text(
                                    text = if (latest != null) {
                                        formatTimestampShort(latest.createdAt?.toDate()?.time)
                                    } else {
                                        stringResource(R.string.sleep_tap_to_log)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (latest != null) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Health Connect Access Card (honest availability & foreground-only note)
        item {
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("health_connect_summary_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hc_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (healthConnectState.availability == HealthConnectAvailability.AVAILABLE) {
                                    stringResource(
                                        R.string.hc_profile_status_desc,
                                        healthConnectState.grantedCount,
                                        HealthConnectMetric.entries.size
                                    )
                                } else {
                                    stringResource(R.string.hc_status_unavailable)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (healthConnectState.importedRecords.isNotEmpty()) {
                            StatusPill(
                                label = stringResource(
                                    R.string.hc_summary_count,
                                    healthConnectState.importedRecords.size
                                ),
                                accentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenHealthConnect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("health_open_connect_button")
                    ) {
                        Text(stringResource(R.string.hc_open_hub))
                    }
                }
            }
        }

        when (state) {
            is DataUiState.Loading -> item {
                LoadingPanel(label = stringResource(R.string.common_loading))
            }

            is DataUiState.Error -> item {
                ErrorBanner(message = stringResource(R.string.common_error_prefix, state.message))
            }

            is DataUiState.Success -> {
                if (metrics.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = stringResource(R.string.health_empty_title),
                            body = stringResource(R.string.health_empty_body),
                            actionLabel = stringResource(R.string.sleep_log_button),
                            onAction = {
                                sleepDialogBedMin = 23 * 60
                                sleepDialogWakeMin = 7 * 60
                                sleepDialogFromTimer = false
                                showSleepDialog = true
                            },
                            icon = Icons.Rounded.Bedtime,
                            testTag = "health_empty_add_button"
                        )
                    }
                } else {
                    item {
                        Text(
                            text = stringResource(R.string.sleep_history_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(metrics, key = { it.id }) { metric ->
                        val parsedSleep = sleepById[metric.id]
                        if (parsedSleep != null) {
                            SleepSessionHistoryRow(
                                entry = parsedSleep,
                                syncStatus = syncStatusMap[metric.id],
                                onDelete = { onDeleteMeasurement(metric.id) }
                            )
                        } else {
                            HealthMetricRow(
                                metric = metric,
                                syncStatus = syncStatusMap[metric.id],
                                onDelete = { onDeleteMeasurement(metric.id) }
                            )
                        }
                    }
                }
            }
        }

        if (healthConnectState.importedRecords.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.hc_records_section_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(healthConnectState.importedRecords.take(15), key = { it.id }) { imported ->
                HealthConnectImportedRow(record = imported)
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showSleepDialog) {
        AdvancedSleepLogDialog(
            initialBedMinutes = sleepDialogBedMin,
            initialWakeMinutes = sleepDialogWakeMin,
            onDismiss = { showSleepDialog = false },
            onSave = { durationHours, encodedNote, recordedAtMillis ->
                onAddMeasurement(
                    HealthMetricType.SLEEP_HOURS,
                    durationHours,
                    null,
                    encodedNote,
                    recordedAtMillis
                )
                if (sleepDialogFromTimer) {
                    onCancelSleepTimer()
                }
                showSleepDialog = false
            }
        )
    }

    if (showAddDialog) {
        AddHealthMetricDialog(
            initialType = preselectedMetricType,
            onDismiss = onDismissAddDialog,
            onSwitchToSleepDialog = {
                onDismissAddDialog()
                sleepDialogBedMin = 23 * 60
                sleepDialogWakeMin = 7 * 60
                sleepDialogFromTimer = false
                showSleepDialog = true
            },
            onConfirm = { type, value, secondary, note ->
                onAddMeasurement(type, value, secondary, note, System.currentTimeMillis())
                onDismissAddDialog()
            }
        )
    }
}

@Composable
private fun HealthMetricRow(
    metric: HealthMetricDto,
    syncStatus: String?,
    onDelete: () -> Unit
) {
    val type = HealthMetricType.fromRaw(metric.metricType)
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = type.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(type.labelRes()),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val displayVal = if (type == HealthMetricType.BLOOD_PRESSURE && metric.secondaryValue != null) {
                    "${formatDecimalClean(metric.value)}/${formatDecimalClean(metric.secondaryValue)} ${metric.unit}"
                } else {
                    "${formatDecimalClean(metric.value)} ${metric.unit}"
                }
                Text(
                    text = displayVal,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimestampShort(metric.createdAt?.toDate()?.time),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        label = stringResource(R.string.hc_badge_manual),
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                    SyncStateBadge(
                        status = syncStatus,
                        pendingLabel = stringResource(R.string.sync_badge_pending),
                        failedLabel = stringResource(R.string.sync_badge_failed),
                        syncedLabel = stringResource(R.string.sync_badge_synced)
                    )
                }
                if (!metric.note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metric.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("health_delete_${metric.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.health_cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HealthConnectImportedRow(record: UnifiedHealthRecord) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${record.valueFormatted} ${record.unit}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimestampShort(record.timestampMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        label = stringResource(R.string.hc_badge_imported),
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(R.string.hc_source_device_label, record.sourceDevice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddHealthMetricDialog(
    initialType: HealthMetricType = HealthMetricType.BLOOD_PRESSURE,
    onDismiss: () -> Unit,
    onSwitchToSleepDialog: () -> Unit,
    onConfirm: (HealthMetricType, Double, Double?, String?) -> Unit
) {
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var valueText by remember { mutableStateOf("") }
    var secondaryText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val errInvalid = stringResource(R.string.health_validation_error)
    val errRange = stringResource(R.string.health_validation_range)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.health_add_measurement)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthMetricType.activeTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                if (type == HealthMetricType.SLEEP_HOURS) {
                                    onSwitchToSleepDialog()
                                } else {
                                    selectedType = type
                                    validationError = null
                                }
                            },
                            label = { Text(text = stringResource(type.labelRes())) }
                        )
                    }
                }

                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it
                        validationError = null
                    },
                    label = {
                        Text(
                            if (selectedType == HealthMetricType.BLOOD_PRESSURE) {
                                stringResource(R.string.health_input_systolic)
                            } else {
                                "${stringResource(R.string.health_input_value)} (${selectedType.unitLabel})"
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_value_input")
                )

                if (selectedType == HealthMetricType.BLOOD_PRESSURE) {
                    OutlinedTextField(
                        value = secondaryText,
                        onValueChange = {
                            secondaryText = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.health_input_diastolic)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("health_secondary_input")
                    )
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(200) },
                    label = { Text("${stringResource(R.string.common_note)} (${stringResource(R.string.common_optional)})") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val primary = valueText.toDoubleOrNull()
                    if (primary == null || primary <= 0.0) {
                        validationError = errInvalid
                        return@Button
                    }
                    if (primary > 500.0) {
                        validationError = errRange
                        return@Button
                    }
                    val secondary = if (selectedType == HealthMetricType.BLOOD_PRESSURE) {
                        val s = secondaryText.toDoubleOrNull()
                        if (s == null || s <= 0.0 || s > 300.0) {
                            validationError = errRange
                            return@Button
                        }
                        s
                    } else null

                    onConfirm(selectedType, primary, secondary, noteText.ifBlank { null })
                },
                modifier = Modifier.testTag("health_save_button")
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

private fun HealthMetricType.icon(): ImageVector = when (this) {
    HealthMetricType.BLOOD_PRESSURE -> Icons.Rounded.MonitorHeart
    HealthMetricType.WEIGHT_KG -> Icons.Rounded.MonitorWeight
    else -> Icons.Rounded.Bedtime
}

private fun HealthMetricType.labelRes(): Int = when (this) {
    HealthMetricType.BLOOD_PRESSURE -> R.string.health_type_blood_pressure
    HealthMetricType.WEIGHT_KG -> R.string.health_type_weight
    else -> R.string.health_type_sleep
}
