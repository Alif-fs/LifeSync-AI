package com.example.ui.nutrition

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import com.example.ui.components.BiometricCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingPanel
import com.example.ui.components.MetricValueText
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStateBadge
import com.example.ui.components.formatDecimalClean
import com.example.ui.components.formatTimestampShort
import com.example.viewmodel.DataUiState

@Composable
fun NutritionScreen(
    state: DataUiState<List<NutritionLogDto>>,
    showAddDialog: Boolean,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddLog: (String, MealType, Double, Double?, Double?, Double?, Double?, String?, Double?, String?) -> Unit,
    onDeleteLog: (String) -> Unit,
    onOpenFoodScanner: () -> Unit = {},
    syncStatusMap: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val logs = (state as? DataUiState.Success)?.data.orEmpty()
    val totalCalories = logs.sumOf { it.calories }
    val totalWater = logs.sumOf { it.waterMl ?: 0.0 }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.nutrition_title),
                subtitle = stringResource(R.string.nutrition_subtitle)
            )
        }

        // Honest Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BiometricCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.nutrition_summary_calories),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MetricValueText(
                            value = if (logs.isEmpty()) stringResource(R.string.common_no_data_dash) else formatDecimalClean(totalCalories),
                            unit = if (logs.isNotEmpty()) stringResource(R.string.common_unit_kcal) else null
                        )
                    }
                }
                BiometricCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.nutrition_summary_water),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MetricValueText(
                            value = if (totalWater <= 0.0) stringResource(R.string.common_no_data_dash) else formatDecimalClean(totalWater),
                            unit = if (totalWater > 0.0) stringResource(R.string.common_unit_ml) else null
                        )
                    }
                }
            }
        }

        // 1-Tap Quick Water Row
        item {
            val waterTitle = stringResource(R.string.nutrition_water_glass_name)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.nutrition_quick_water),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        onAddLog(waterTitle, MealType.WATER, 0.0, null, null, null, null, null, 250.0, null)
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("nutrition_quick_water_250")
                ) {
                    Text(stringResource(R.string.nutrition_quick_water_250))
                }
                OutlinedButton(
                    onClick = {
                        onAddLog(waterTitle, MealType.WATER, 0.0, null, null, null, null, null, 500.0, null)
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("nutrition_quick_water_500")
                ) {
                    Text(stringResource(R.string.nutrition_quick_water_500))
                }
            }
        }

        // Clean AI Food Scanner Entry Card
        item {
            BiometricCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.scanner_entry_card_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.scanner_entry_card_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = onOpenFoodScanner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("nutrition_open_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.scanner_entry_cta))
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
                if (logs.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = stringResource(R.string.nutrition_empty_title),
                            body = stringResource(R.string.nutrition_empty_body),
                            actionLabel = stringResource(R.string.nutrition_add_entry),
                            onAction = onOpenAddDialog,
                            illustrationRes = R.drawable.img_nutrition_empty,
                            illustrationContentDescription = stringResource(R.string.cd_nutrition_empty_art),
                            testTag = "nutrition_empty_add_button"
                        )
                    }
                } else {
                    items(logs, key = { it.id }) { entry ->
                        NutritionRow(
                            entry = entry,
                            syncStatus = syncStatusMap[entry.id],
                            onDelete = { onDeleteLog(entry.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showAddDialog) {
        AddNutritionDialog(
            onDismiss = onDismissAddDialog,
            onConfirm = { title, mealType, calories, protein, carbs, fat, fiber, serving, water, note ->
                onAddLog(title, mealType, calories, protein, carbs, fat, fiber, serving, water, note)
                onDismissAddDialog()
            }
        )
    }
}

@Composable
private fun NutritionRow(
    entry: NutritionLogDto,
    syncStatus: String?,
    onDelete: () -> Unit
) {
    val mealType = MealType.fromRaw(entry.mealType)
    val isWater = mealType == MealType.WATER
    val accent = if (isWater) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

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
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isWater) Icons.Rounded.WaterDrop else Icons.Rounded.Restaurant,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val summary = buildString {
                    append(stringResource(mealType.labelRes()))
                    if (!entry.servingSize.isNullOrBlank()) {
                        append(" · ${entry.servingSize}")
                    }
                    if (entry.calories > 0.0) {
                        append(" · ~${formatDecimalClean(entry.calories)} kcal")
                    }
                    if (entry.waterMl != null && entry.waterMl > 0.0) {
                        append(" · ${formatDecimalClean(entry.waterMl)} ml")
                    }
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent
                )
                val macroSummary = buildList {
                    if (entry.proteinGrams != null && entry.proteinGrams > 0.0) add("P ${formatDecimalClean(entry.proteinGrams)}g")
                    if (entry.carbsGrams != null && entry.carbsGrams > 0.0) add("C ${formatDecimalClean(entry.carbsGrams)}g")
                    if (entry.fatGrams != null && entry.fatGrams > 0.0) add("F ${formatDecimalClean(entry.fatGrams)}g")
                    if (entry.fiberGrams != null && entry.fiberGrams > 0.0) add("Fib ${formatDecimalClean(entry.fiberGrams)}g")
                }.joinToString(" · ")
                if (macroSummary.isNotEmpty()) {
                    Text(
                        text = macroSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!entry.note.isNullOrBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimestampShort(entry.createdAt?.toDate()?.time),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                modifier = Modifier.testTag("nutrition_delete_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.nutrition_cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddNutritionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, MealType, Double, Double?, Double?, Double?, Double?, String?, Double?, String?) -> Unit
) {
    var mealType by remember { mutableStateOf(MealType.LUNCH) }
    var title by remember { mutableStateOf("") }
    var servingSize by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("") }
    var water by remember { mutableStateOf("") }
    var showMacros by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val defaultWaterTitle = stringResource(R.string.nutrition_water_glass_name)
    val errTitle = stringResource(R.string.nutrition_validation_title)
    val errCalories = stringResource(R.string.nutrition_validation_calories)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.nutrition_add_entry)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealType.entries.forEach { type ->
                        FilterChip(
                            selected = mealType == type,
                            onClick = {
                                mealType = type
                                if (type == MealType.WATER && title.isBlank()) {
                                    title = defaultWaterTitle
                                }
                                validationError = null
                            },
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
                    label = { Text(stringResource(R.string.nutrition_input_title)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nutrition_title_input")
                )
                if (mealType == MealType.WATER) {
                    OutlinedTextField(
                        value = water,
                        onValueChange = { water = it },
                        label = { Text(stringResource(R.string.nutrition_input_water)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = servingSize,
                        onValueChange = { servingSize = it.take(80) },
                        label = { Text(stringResource(R.string.nutrition_input_serving)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = calories,
                        onValueChange = {
                            calories = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.nutrition_input_calories)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nutrition_calories_input")
                    )
                    TextButton(
                        onClick = { showMacros = !showMacros },
                        modifier = Modifier.testTag("nutrition_toggle_macros")
                    ) {
                        Text(
                            text = stringResource(
                                if (showMacros) R.string.nutrition_hide_macros else R.string.nutrition_add_macros
                            )
                        )
                        Icon(
                            imageVector = if (showMacros) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedVisibility(visible = showMacros) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = protein,
                                    onValueChange = { protein = it },
                                    label = { Text(stringResource(R.string.nutrition_input_protein)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = carbs,
                                    onValueChange = { carbs = it },
                                    label = { Text(stringResource(R.string.nutrition_input_carbs)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = fat,
                                    onValueChange = { fat = it },
                                    label = { Text(stringResource(R.string.nutrition_input_fat)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = fiber,
                                    onValueChange = { fiber = it },
                                    label = { Text(stringResource(R.string.nutrition_input_fiber)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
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
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = errTitle
                        return@Button
                    }
                    val calVal = if (mealType == MealType.WATER) 0.0 else calories.toDoubleOrNull() ?: 0.0
                    if (calVal < 0.0 || calVal > 20000.0) {
                        validationError = errCalories
                        return@Button
                    }
                    onConfirm(
                        cleanTitle,
                        mealType,
                        calVal,
                        protein.toDoubleOrNull()?.coerceIn(0.0, 500.0),
                        carbs.toDoubleOrNull()?.coerceIn(0.0, 1000.0),
                        fat.toDoubleOrNull()?.coerceIn(0.0, 500.0),
                        fiber.toDoubleOrNull()?.coerceIn(0.0, 500.0),
                        servingSize.trim().takeIf { it.isNotEmpty() },
                        water.toDoubleOrNull()?.coerceIn(0.0, 10000.0),
                        null
                    )
                },
                modifier = Modifier.testTag("nutrition_save_button")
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

private fun MealType.labelRes(): Int = when (this) {
    MealType.BREAKFAST -> R.string.nutrition_meal_breakfast
    MealType.LUNCH -> R.string.nutrition_meal_lunch
    MealType.DINNER -> R.string.nutrition_meal_dinner
    MealType.SNACK -> R.string.nutrition_meal_snack
    MealType.WATER -> R.string.nutrition_meal_water
}
