package com.example.ui.foodscanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.foodscanner.ScannedFoodItem
import com.example.data.foodscanner.UncertaintyLevel
import com.example.ui.components.formatDecimalClean
import java.util.UUID

@Composable
fun EditScannedFoodItemDialog(
    item: ScannedFoodItem?,
    onDismiss: () -> Unit,
    onSave: (ScannedFoodItem) -> Unit
) {
    val isNewItem = item == null
    var name by remember(item) { mutableStateOf(item?.name.orEmpty()) }
    var servingSize by remember(item) { mutableStateOf(item?.servingSize.orEmpty()) }
    var calories by remember(item) {
        mutableStateOf(item?.let { formatDecimalClean(it.estimatedCalories) }.orEmpty())
    }
    var protein by remember(item) {
        mutableStateOf(item?.let { formatDecimalClean(it.estimatedProteinGrams) }.orEmpty())
    }
    var carbs by remember(item) {
        mutableStateOf(item?.let { formatDecimalClean(it.estimatedCarbsGrams) }.orEmpty())
    }
    var fat by remember(item) {
        mutableStateOf(item?.let { formatDecimalClean(it.estimatedFatGrams) }.orEmpty())
    }
    var fiber by remember(item) {
        mutableStateOf(item?.let { formatDecimalClean(it.estimatedFiberGrams) }.orEmpty())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errName = stringResource(R.string.scanner_validation_item_name)
    val errServing = stringResource(R.string.scanner_validation_serving)
    val errNumber = stringResource(R.string.scanner_validation_number)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isNewItem) R.string.scanner_add_missing_item else R.string.scanner_edit_item_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.scanner_field_food_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_edit_name_input")
                )
                OutlinedTextField(
                    value = servingSize,
                    onValueChange = {
                        servingSize = it.take(80)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.scanner_field_serving_size)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_edit_serving_input")
                )
                OutlinedTextField(
                    value = calories,
                    onValueChange = {
                        calories = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.scanner_field_approx_calories)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_edit_calories_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = {
                            protein = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.nutrition_input_protein)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = {
                            carbs = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.nutrition_input_carbs)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat,
                        onValueChange = {
                            fat = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.nutrition_input_fat)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber,
                        onValueChange = {
                            fiber = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.nutrition_input_fiber)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanServing = servingSize.trim()
                    if (cleanName.isEmpty()) {
                        errorMessage = errName
                        return@Button
                    }
                    if (cleanServing.isEmpty()) {
                        errorMessage = errServing
                        return@Button
                    }
                    val calVal = calories.trim().ifEmpty { "0" }.toDoubleOrNull()
                    val proVal = protein.trim().ifEmpty { "0" }.toDoubleOrNull()
                    val carbVal = carbs.trim().ifEmpty { "0" }.toDoubleOrNull()
                    val fatVal = fat.trim().ifEmpty { "0" }.toDoubleOrNull()
                    val fibVal = fiber.trim().ifEmpty { "0" }.toDoubleOrNull()

                    if (calVal == null || calVal !in 0.0..10000.0 ||
                        proVal == null || proVal !in 0.0..500.0 ||
                        carbVal == null || carbVal !in 0.0..1000.0 ||
                        fatVal == null || fatVal !in 0.0..500.0 ||
                        fibVal == null || fibVal !in 0.0..200.0
                    ) {
                        errorMessage = errNumber
                        return@Button
                    }

                    val edited = (item ?: ScannedFoodItem(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        servingSize = cleanServing,
                        baseCalories = calVal,
                        baseProteinGrams = proVal,
                        baseCarbsGrams = carbVal,
                        baseFatGrams = fatVal,
                        baseFiberGrams = fibVal,
                        uncertainty = UncertaintyLevel.LOW,
                        uncertaintyNote = ""
                    )).copy(
                        name = cleanName,
                        servingSize = cleanServing,
                        servingMultiplier = 1.0,
                        baseCalories = calVal,
                        baseProteinGrams = proVal,
                        baseCarbsGrams = carbVal,
                        baseFatGrams = fatVal,
                        baseFiberGrams = fibVal,
                        isManuallyEdited = true
                    )
                    onSave(edited)
                },
                modifier = Modifier.testTag("scanner_edit_save_button")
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
