package com.example.ui.activity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SportsScore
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
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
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

@Composable
fun ActivityScreen(
    state: DataUiState<List<ActivityLogDto>>,
    showAddDialog: Boolean,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddActivity: (String, ActivityType, Int, Int?, Double?, Double?, String?) -> Unit,
    onDeleteActivity: (String) -> Unit,
    syncStatusMap: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val logs = (state as? DataUiState.Success)?.data.orEmpty()
    val totalMinutes = logs.sumOf { it.durationMinutes }
    val totalSteps = logs.sumOf { it.steps ?: 0 }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.activity_title),
                subtitle = stringResource(R.string.activity_subtitle)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BiometricCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.activity_summary_minutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MetricValueText(
                            value = if (logs.isEmpty()) stringResource(R.string.common_no_data_dash) else totalMinutes.toString(),
                            unit = if (logs.isNotEmpty()) stringResource(R.string.common_unit_min) else null
                        )
                    }
                }
                BiometricCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.activity_summary_steps),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MetricValueText(
                            value = if (totalSteps <= 0) stringResource(R.string.common_no_data_dash) else totalSteps.toString(),
                            unit = if (totalSteps > 0) stringResource(R.string.common_unit_steps) else null
                        )
                    }
                }
            }
        }

        // 1-Tap Quick Log Row
        item {
            val walkLabel = stringResource(R.string.activity_type_walking)
            val stretchLabel = stringResource(R.string.activity_type_yoga)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.activity_quick_log),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { onAddActivity(walkLabel, ActivityType.WALKING, 15, null, null, null, null) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("activity_quick_walk_15")
                ) {
                    Text(stringResource(R.string.activity_quick_walk_15))
                }
                OutlinedButton(
                    onClick = { onAddActivity(walkLabel, ActivityType.WALKING, 30, null, null, null, null) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("activity_quick_walk_30")
                ) {
                    Text(stringResource(R.string.activity_quick_walk_30))
                }
                OutlinedButton(
                    onClick = { onAddActivity(stretchLabel, ActivityType.YOGA, 10, null, null, null, null) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("activity_quick_stretch_10")
                ) {
                    Text(stringResource(R.string.activity_quick_stretch_10))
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
                if (logs.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = stringResource(R.string.activity_empty_title),
                            body = stringResource(R.string.activity_empty_body),
                            actionLabel = stringResource(R.string.activity_add_entry),
                            onAction = onOpenAddDialog,
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            testTag = "activity_empty_add_button"
                        )
                    }
                } else {
                    items(logs, key = { it.id }) { session ->
                        ActivityRow(
                            session = session,
                            syncStatus = syncStatusMap[session.id],
                            onDelete = { onDeleteActivity(session.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showAddDialog) {
        AddActivityDialog(
            onDismiss = onDismissAddDialog,
            onConfirm = { title, type, duration, steps, distance, kcal, note ->
                onAddActivity(title, type, duration, steps, distance, kcal, note)
                onDismissAddDialog()
            }
        )
    }
}

@Composable
private fun ActivityRow(
    session: ActivityLogDto,
    syncStatus: String?,
    onDelete: () -> Unit
) {
    val type = ActivityType.fromRaw(session.activityType)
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
                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = type.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val details = buildString {
                    append("${session.durationMinutes} min")
                    if (session.steps != null && session.steps > 0) {
                        append(" · ${session.steps} steps")
                    }
                    if (session.distanceKm != null && session.distanceKm > 0.0) {
                        append(" · ${formatDecimalClean(session.distanceKm)} km")
                    }
                }
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimestampShort(session.createdAt?.toDate()?.time),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        label = stringResource(type.labelRes()),
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                    SyncStateBadge(
                        status = syncStatus,
                        pendingLabel = stringResource(R.string.sync_badge_pending),
                        failedLabel = stringResource(R.string.sync_badge_failed),
                        syncedLabel = stringResource(R.string.sync_badge_synced)
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("activity_delete_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.activity_cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, ActivityType, Int, Int?, Double?, Double?, String?) -> Unit
) {
    var selectedType by remember { mutableStateOf(ActivityType.WALKING) }
    var title by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var distance by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var showMoreDetails by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val defaultTypeTitle = stringResource(selectedType.labelRes())
    val errDuration = stringResource(R.string.activity_validation_duration)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.activity_add_entry)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(stringResource(type.labelRes())) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(80)
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.activity_input_title)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_title_input")
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = {
                        duration = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.activity_input_duration)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_duration_input")
                )
                TextButton(
                    onClick = { showMoreDetails = !showMoreDetails },
                    modifier = Modifier.testTag("activity_toggle_details")
                ) {
                    Text(
                        text = stringResource(
                            if (showMoreDetails) R.string.activity_hide_details else R.string.activity_more_details
                        )
                    )
                    Icon(
                        imageVector = if (showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = showMoreDetails) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = steps,
                                onValueChange = { steps = it },
                                label = { Text(stringResource(R.string.activity_input_steps)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = distance,
                                onValueChange = { distance = it },
                                label = { Text(stringResource(R.string.activity_input_distance)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = calories,
                            onValueChange = { calories = it },
                            label = { Text(stringResource(R.string.activity_input_calories)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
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
                    val cleanTitle = title.trim().ifEmpty { defaultTypeTitle }
                    val dur = duration.toIntOrNull()
                    if (dur == null || dur !in 1..1440) {
                        validationError = errDuration
                        return@Button
                    }
                    onConfirm(
                        cleanTitle,
                        selectedType,
                        dur,
                        steps.toIntOrNull()?.coerceIn(0, 200000),
                        distance.toDoubleOrNull()?.coerceIn(0.0, 500.0),
                        calories.toDoubleOrNull()?.coerceIn(0.0, 15000.0),
                        null
                    )
                },
                modifier = Modifier.testTag("activity_save_button")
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

private fun ActivityType.icon(): ImageVector = when (this) {
    ActivityType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
    ActivityType.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
    ActivityType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
    ActivityType.STRENGTH -> Icons.Rounded.FitnessCenter
    ActivityType.YOGA -> Icons.Rounded.SelfImprovement
    ActivityType.OTHER -> Icons.Rounded.SportsScore
}

private fun ActivityType.labelRes(): Int = when (this) {
    ActivityType.WALKING -> R.string.activity_type_walking
    ActivityType.RUNNING -> R.string.activity_type_running
    ActivityType.CYCLING -> R.string.activity_type_cycling
    ActivityType.STRENGTH -> R.string.activity_type_strength
    ActivityType.YOGA -> R.string.activity_type_yoga
    ActivityType.OTHER -> R.string.activity_type_other
}
