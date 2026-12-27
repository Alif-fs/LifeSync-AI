package com.example.ui.foodscanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.foodscanner.FoodImageProcessor
import com.example.data.foodscanner.FoodScanValidation
import com.example.data.foodscanner.PreparedFoodImage
import com.example.data.foodscanner.ScannedFoodItem
import com.example.data.foodscanner.UncertaintyLevel
import com.example.data.remote.MealType
import com.example.ui.components.BiometricCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDecimalClean
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.FoodScannerErrorType
import com.example.viewmodel.FoodScannerUiState
import java.io.File

@Composable
fun FoodScannerScreen(
    uiState: FoodScannerUiState,
    isOnline: Boolean,
    isGuest: Boolean,
    onRegisterTempFile: (File) -> Unit,
    onPhotoReady: (android.content.Context, android.net.Uri) -> Unit,
    onAnalyzeClick: () -> Unit,
    onMealTitleChange: (String) -> Unit,
    onMealTypeChange: (MealType) -> Unit,
    onUserNoteChange: (String) -> Unit,
    onServingMultiplierChange: (String, Double) -> Unit,
    onToggleRejectItem: (String) -> Unit,
    onSaveEditedItem: (ScannedFoodItem) -> Unit,
    onConfirmMeal: () -> Unit,
    onResetScanner: () -> Unit,
    onOpenManualLogging: () -> Unit,
    onMealSavedDone: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showCameraPermissionDenied by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ScannedFoodItem?>(null) }
    var showAddMissingDialog by remember { mutableStateOf(false) }
    var showRejectedList by remember { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        if (uiState is FoodScannerUiState.Saved) {
            onMealSavedDone(uiState.mealTitle, uiState.savedOfflineGuest)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            showCameraPermissionDenied = false
            onPhotoReady(context, uri)
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            val file = FoodImageProcessor.createTempCaptureFile(context)
            onRegisterTempFile(file)
            val uri = FoodImageProcessor.getFileProviderUri(context, file)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showCameraPermissionDenied = false
            launchCamera()
        } else {
            showCameraPermissionDenied = true
        }
    }

    val requestOrOpenCamera: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showCameraPermissionDenied = false
            onPhotoReady(context, uri)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.scanner_title),
                subtitle = stringResource(R.string.scanner_subtitle)
            )
        }

        if (!isOnline) {
            item {
                OfflineNoticeBanner(onOpenManualLogging = onOpenManualLogging)
            }
        }

        if (showCameraPermissionDenied) {
            item {
                ErrorBanner(message = stringResource(R.string.scanner_camera_permission_denied))
            }
        }

        when (uiState) {
            FoodScannerUiState.Idle, is FoodScannerUiState.Saved -> {
                item {
                    ScannerStartCard(
                        onOpenCamera = requestOrOpenCamera,
                        onChoosePhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenManualLogging = onOpenManualLogging
                    )
                }
                item {
                    HonestyDisclaimerCard()
                }
            }

            is FoodScannerUiState.Preview -> {
                item {
                    FoodPhotoPreviewCard(image = uiState.image)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onAnalyzeClick,
                            enabled = isOnline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("scanner_analyze_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isOnline) R.string.scanner_action_analyze
                                    else R.string.scanner_offline_analyze_disabled
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = requestOrOpenCamera,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scanner_retake_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_action_retake), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scanner_repick_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_action_gallery), maxLines = 1)
                            }
                        }
                        TextButton(
                            onClick = onOpenManualLogging,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.scanner_action_manual_instead))
                        }
                    }
                }
                item { HonestyDisclaimerCard() }
            }

            is FoodScannerUiState.Analyzing -> {
                item { FoodPhotoPreviewCard(image = uiState.image) }
                item {
                    BiometricCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = stringResource(R.string.scanner_analyzing_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.scanner_analyzing_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusPill(
                                label = stringResource(R.string.scanner_appcheck_badge),
                                accentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            is FoodScannerUiState.Error -> {
                if (uiState.image != null) {
                    item { FoodPhotoPreviewCard(image = uiState.image) }
                }
                item {
                    val message = when (uiState.type) {
                        FoodScannerErrorType.OFFLINE -> stringResource(R.string.scanner_err_offline)
                        FoodScannerErrorType.TIMEOUT -> stringResource(R.string.scanner_err_timeout)
                        FoodScannerErrorType.INVALID_IMAGE -> stringResource(R.string.scanner_err_invalid_image)
                        FoodScannerErrorType.EMPTY_RESPONSE -> stringResource(R.string.scanner_err_empty_ai)
                        FoodScannerErrorType.MALFORMED_RESPONSE -> stringResource(R.string.scanner_err_malformed_ai)
                        FoodScannerErrorType.OUT_OF_RANGE -> stringResource(R.string.scanner_err_out_of_range)
                        FoodScannerErrorType.NO_FOOD_DETECTED -> stringResource(R.string.scanner_err_no_food)
                        FoodScannerErrorType.SAVE_FAILED -> stringResource(R.string.scanner_err_save_failed)
                        FoodScannerErrorType.VALIDATION -> stringResource(R.string.scanner_err_validation)
                        FoodScannerErrorType.ANALYSIS_FAILED -> uiState.detailMessage
                            ?: stringResource(R.string.scanner_err_generic)
                    }
                    ErrorBanner(message = message)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (uiState.image != null && isOnline) {
                            Button(
                                onClick = onAnalyzeClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("scanner_retry_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.common_retry))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = requestOrOpenCamera,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_action_retake), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenManualLogging,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_action_manual_log), maxLines = 1)
                            }
                        }
                    }
                }
            }

            is FoodScannerUiState.Review -> {
                val activeItems = uiState.items.filterNot { it.rejected }
                val rejectedItems = uiState.items.filter { it.rejected }
                val totals = uiState.analysis.copy(items = uiState.items).computeActiveTotals()
                val canConfirm = FoodScanValidation.canConfirmMeal(uiState.editableTitle, uiState.items)

                item { FoodPhotoPreviewCard(image = uiState.image, compact = true) }

                item {
                    UnconfirmedEstimateBanner(
                        overallUncertainty = uiState.analysis.overallUncertainty,
                        disclaimer = uiState.analysis.overallDisclaimer
                    )
                }

                item {
                    MealSummaryEditorCard(
                        mealTitle = uiState.editableTitle,
                        mealType = uiState.selectedMealType,
                        userNote = uiState.userNote,
                        totals = totals,
                        onMealTitleChange = onMealTitleChange,
                        onMealTypeChange = onMealTypeChange,
                        onUserNoteChange = onUserNoteChange
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.scanner_detected_items_title, activeItems.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(
                            onClick = { showAddMissingDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scanner_add_missing_item_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.scanner_add_item_short))
                        }
                    }
                }

                if (activeItems.isEmpty()) {
                    item {
                        ErrorBanner(message = stringResource(R.string.scanner_all_rejected_warning))
                    }
                } else {
                    items(activeItems, key = { it.id }) { foodItem ->
                        ScannedFoodItemCard(
                            item = foodItem,
                            onMultiplierSelect = { mult -> onServingMultiplierChange(foodItem.id, mult) },
                            onEdit = { editingItem = foodItem },
                            onReject = { onToggleRejectItem(foodItem.id) }
                        )
                    }
                }

                if (rejectedItems.isNotEmpty()) {
                    item {
                        OutlinedButton(
                            onClick = { showRejectedList = !showRejectedList },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (showRejectedList) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.scanner_rejected_section, rejectedItems.size))
                        }
                    }
                    item {
                        AnimatedVisibility(visible = showRejectedList) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rejectedItems.forEach { rejected ->
                                    BiometricCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rejected.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = { onToggleRejectItem(rejected.id) },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(stringResource(R.string.scanner_action_restore))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onConfirmMeal,
                            enabled = canConfirm && !uiState.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("scanner_confirm_save_button")
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    when {
                                        isGuest -> R.string.scanner_action_confirm_local
                                        !isOnline -> R.string.scanner_action_confirm_offline
                                        else -> R.string.scanner_action_confirm_save
                                    }
                                )
                            )
                        }
                        OutlinedButton(
                            onClick = onResetScanner,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scanner_discard_button")
                        ) {
                            Text(stringResource(R.string.scanner_action_discard))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(48.dp)) }
    }

    val itemBeingEdited = editingItem
    if (itemBeingEdited != null) {
        EditScannedFoodItemDialog(
            item = itemBeingEdited,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onSaveEditedItem(updated)
                editingItem = null
            }
        )
    }

    if (showAddMissingDialog) {
        EditScannedFoodItemDialog(
            item = null,
            onDismiss = { showAddMissingDialog = false },
            onSave = { newItem ->
                onSaveEditedItem(newItem)
                showAddMissingDialog = false
            }
        )
    }
}

@Composable
private fun ScannerStartCard(
    onOpenCamera: () -> Unit,
    onChoosePhoto: () -> Unit,
    onOpenManualLogging: () -> Unit
) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scanner_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.scanner_card_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            StatusPill(
                label = stringResource(R.string.scanner_bd_cuisine_badge),
                accentColor = MaterialTheme.colorScheme.secondary
            )

            Button(
                onClick = onOpenCamera,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("scanner_open_camera_button")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.scanner_action_open_camera))
            }

            OutlinedButton(
                onClick = onChoosePhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("scanner_choose_photo_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.scanner_action_gallery))
            }

            TextButton(
                onClick = onOpenManualLogging,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("scanner_manual_entry_button")
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.scanner_action_manual_log))
            }
        }
    }
}

@Composable
private fun FoodPhotoPreviewCard(
    image: PreparedFoodImage,
    compact: Boolean = false
) {
    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Image(
                bitmap = image.bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.scanner_cd_food_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 168.dp else 260.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${image.width}×${image.height} px · ${(image.sizeBytes / 1024).coerceAtLeast(1)} KB",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    label = stringResource(R.string.scanner_appcheck_badge),
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun OfflineNoticeBanner(onOpenManualLogging: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scanner_offline_banner_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.scanner_offline_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onOpenManualLogging,
                modifier = Modifier.height(48.dp)
            ) {
                Text(stringResource(R.string.scanner_action_manual_short))
            }
        }
    }
}

@Composable
private fun HonestyDisclaimerCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.scanner_honesty_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.scanner_honesty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.scanner_security_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun UnconfirmedEstimateBanner(
    overallUncertainty: UncertaintyLevel,
    disclaimer: String
) {
    val accent = when (overallUncertainty) {
        UncertaintyLevel.LOW -> MaterialTheme.colorScheme.primary
        UncertaintyLevel.MEDIUM -> MaterialTheme.colorScheme.secondary
        UncertaintyLevel.HIGH -> MaterialTheme.colorScheme.error
    }
    val labelRes = when (overallUncertainty) {
        UncertaintyLevel.LOW -> R.string.scanner_uncertainty_low
        UncertaintyLevel.MEDIUM -> R.string.scanner_uncertainty_medium
        UncertaintyLevel.HIGH -> R.string.scanner_uncertainty_high
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.scanner_unconfirmed_banner_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(label = stringResource(labelRes), accentColor = accent)
            }
            Text(
                text = disclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MealSummaryEditorCard(
    mealTitle: String,
    mealType: MealType,
    userNote: String,
    totals: com.example.data.foodscanner.MealNutritionTotals,
    onMealTitleChange: (String) -> Unit,
    onMealTypeChange: (MealType) -> Unit,
    onUserNoteChange: (String) -> Unit
) {
    val editableMealTypes = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK)

    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = mealTitle,
                onValueChange = onMealTitleChange,
                label = { Text(stringResource(R.string.scanner_field_meal_title)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scanner_meal_title_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                editableMealTypes.forEach { type ->
                    val labelRes = when (type) {
                        MealType.BREAKFAST -> R.string.nutrition_meal_breakfast
                        MealType.LUNCH -> R.string.nutrition_meal_lunch
                        MealType.DINNER -> R.string.nutrition_meal_dinner
                        else -> R.string.nutrition_meal_snack
                    }
                    FilterChip(
                        selected = mealType == type,
                        onClick = { onMealTypeChange(type) },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.scanner_approx_totals_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "~${formatDecimalClean(totals.approximateCalories)}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.common_unit_kcal),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (totals.rangeMinCalories != null && totals.rangeMaxCalories != null) {
                        Text(
                            text = "(~${formatDecimalClean(totals.rangeMinCalories)}–${formatDecimalClean(totals.rangeMaxCalories)})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MacroStatChip(stringResource(R.string.scanner_macro_protein), "~${formatDecimalClean(totals.proteinGrams)}g", Modifier.weight(1f))
                MacroStatChip(stringResource(R.string.scanner_macro_carbs), "~${formatDecimalClean(totals.carbsGrams)}g", Modifier.weight(1f))
                MacroStatChip(stringResource(R.string.scanner_macro_fat), "~${formatDecimalClean(totals.fatGrams)}g", Modifier.weight(1f))
                MacroStatChip(stringResource(R.string.scanner_macro_fiber), "~${formatDecimalClean(totals.fiberGrams)}g", Modifier.weight(1f))
            }

            OutlinedTextField(
                value = userNote,
                onValueChange = onUserNoteChange,
                label = { Text(stringResource(R.string.scanner_field_optional_note)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MacroStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScannedFoodItemCard(
    item: ScannedFoodItem,
    onMultiplierSelect: (Double) -> Unit,
    onEdit: () -> Unit,
    onReject: () -> Unit
) {
    val uncertaintyAccent = when (item.uncertainty) {
        UncertaintyLevel.LOW -> MaterialTheme.colorScheme.primary
        UncertaintyLevel.MEDIUM -> MaterialTheme.colorScheme.secondary
        UncertaintyLevel.HIGH -> MaterialTheme.colorScheme.error
    }
    val uncertaintyLabel = when (item.uncertainty) {
        UncertaintyLevel.LOW -> R.string.scanner_uncertainty_low
        UncertaintyLevel.MEDIUM -> R.string.scanner_uncertainty_medium
        UncertaintyLevel.HIGH -> R.string.scanner_uncertainty_high
    }
    val multipliers = listOf(0.5, 1.0, 1.5, 2.0)

    BiometricCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!item.banglaName.isNullOrBlank() && item.banglaName != item.name) {
                        Text(
                            text = item.banglaName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = item.servingSize,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("scanner_edit_item_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.scanner_cd_edit_item),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onReject,
                    modifier = Modifier.testTag("scanner_reject_item_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.scanner_cd_reject_item),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = stringResource(uncertaintyLabel), accentColor = uncertaintyAccent)
                if (item.isBengaliDish) {
                    StatusPill(
                        label = stringResource(R.string.scanner_bd_tag),
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (item.isManuallyEdited) {
                    StatusPill(
                        label = stringResource(R.string.scanner_edited_badge),
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val rangeText = if (item.scaledRangeMin != null && item.scaledRangeMax != null) {
                " (~${formatDecimalClean(item.scaledRangeMin!!)}–${formatDecimalClean(item.scaledRangeMax!!)} kcal)"
            } else ""

            Text(
                text = "~${formatDecimalClean(item.estimatedCalories)} kcal$rangeText · P ${formatDecimalClean(item.estimatedProteinGrams)}g · C ${formatDecimalClean(item.estimatedCarbsGrams)}g · F ${formatDecimalClean(item.estimatedFatGrams)}g · Fib ${formatDecimalClean(item.estimatedFiberGrams)}g",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.uncertaintyNote.isNotBlank()) {
                Text(
                    text = item.uncertaintyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                multipliers.forEach { mult ->
                    val label = if (mult % 1.0 == 0.0) "${mult.toInt()}×" else "${mult}×"
                    FilterChip(
                        selected = item.servingMultiplier == mult,
                        onClick = { onMultiplierSelect(mult) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}
