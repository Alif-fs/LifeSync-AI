package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppLanguage
import com.example.data.foodscanner.FoodImageAnalyzer
import com.example.data.foodscanner.FoodImageProcessor
import com.example.data.foodscanner.FoodScanAnalysisResult
import com.example.data.foodscanner.FoodScanValidation
import com.example.data.foodscanner.FoodScanValidationError
import com.example.data.foodscanner.FoodScannerRepository
import com.example.data.foodscanner.PreparedFoodImage
import com.example.data.foodscanner.ScannedFoodItem
import com.example.data.foodscanner.UncertaintyLevel
import com.example.data.remote.MealType
import com.example.data.repository.LifeSyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "FoodScannerViewModel"

enum class FoodScannerErrorType {
    OFFLINE,
    TIMEOUT,
    INVALID_IMAGE,
    EMPTY_RESPONSE,
    MALFORMED_RESPONSE,
    OUT_OF_RANGE,
    NO_FOOD_DETECTED,
    ANALYSIS_FAILED,
    SAVE_FAILED,
    VALIDATION
}

sealed interface FoodScannerUiState {
    data object Idle : FoodScannerUiState
    data class Preview(val image: PreparedFoodImage) : FoodScannerUiState
    data class Analyzing(val image: PreparedFoodImage) : FoodScannerUiState
    data class Review(
        val image: PreparedFoodImage,
        val analysis: FoodScanAnalysisResult,
        val editableTitle: String,
        val selectedMealType: MealType,
        val items: List<ScannedFoodItem>,
        val userNote: String = "",
        val isSaving: Boolean = false
    ) : FoodScannerUiState
    data class Error(
        val type: FoodScannerErrorType,
        val image: PreparedFoodImage? = null,
        val detailMessage: String? = null
    ) : FoodScannerUiState
    data class Saved(
        val mealTitle: String,
        val savedOfflineGuest: Boolean,
        val mealId: String
    ) : FoodScannerUiState
}

fun interface ConfirmedMealWriter {
    suspend fun saveConfirmedMeal(
        title: String,
        mealType: MealType,
        calories: Double,
        proteinGrams: Double?,
        carbsGrams: Double?,
        fatGrams: Double?,
        fiberGrams: Double?,
        servingSize: String?,
        note: String?
    ): Result<String>
}

class FoodScannerViewModel(
    private val mealWriter: ConfirmedMealWriter,
    private val isGuest: Boolean,
    private val analyzer: FoodImageAnalyzer = FoodScannerRepository()
) : ViewModel() {

    constructor(
        userId: String,
        isGuest: Boolean,
        repository: LifeSyncRepository,
        analyzer: FoodImageAnalyzer = FoodScannerRepository()
    ) : this(
        mealWriter = ConfirmedMealWriter { title, mealType, calories, protein, carbs, fat, fiber, serving, note ->
            repository.addNutritionLog(
                uid = userId,
                isGuest = isGuest,
                title = title,
                mealType = mealType,
                calories = calories,
                proteinGrams = protein,
                carbsGrams = carbs,
                fatGrams = fat,
                fiberGrams = fiber,
                servingSize = serving,
                waterMl = null,
                note = note
            )
        },
        isGuest = isGuest,
        analyzer = analyzer
    )

    private val _uiState = MutableStateFlow<FoodScannerUiState>(FoodScannerUiState.Idle)
    val uiState: StateFlow<FoodScannerUiState> = _uiState.asStateFlow()

    private var activeTempFile: File? = null

    fun registerTempCaptureFile(file: File) {
        if (activeTempFile != file) {
            FoodImageProcessor.deleteTempFile(activeTempFile)
        }
        activeTempFile = file
    }

    fun cleanupTempCaptureFile() {
        FoodImageProcessor.deleteTempFile(activeTempFile)
        activeTempFile = null
    }

    fun onPhotoCapturedOrPicked(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = FoodImageProcessor.loadAndPrepare(context, uri)
            result.fold(
                onSuccess = { prepared ->
                    _uiState.value = FoodScannerUiState.Preview(prepared)
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to load/prepare food photo", error)
                    _uiState.value = FoodScannerUiState.Error(
                        type = FoodScannerErrorType.INVALID_IMAGE,
                        detailMessage = error.localizedMessage
                    )
                }
            )
        }
    }

    fun analyzeCurrentImage(
        isOnline: Boolean,
        appLanguage: AppLanguage
    ) {
        val image = when (val current = _uiState.value) {
            is FoodScannerUiState.Preview -> current.image
            is FoodScannerUiState.Error -> current.image
            else -> null
        } ?: return

        if (!isOnline) {
            _uiState.value = FoodScannerUiState.Error(
                type = FoodScannerErrorType.OFFLINE,
                image = image
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = FoodScannerUiState.Analyzing(image)
            try {
                val result = analyzer.analyzeFoodImage(
                    bitmap = image.bitmap,
                    appLanguage = appLanguage
                )
                result.fold(
                    onSuccess = { analysis ->
                        if (analysis.noFoodDetected || analysis.items.isEmpty()) {
                            _uiState.value = FoodScannerUiState.Error(
                                type = FoodScannerErrorType.NO_FOOD_DETECTED,
                                image = image,
                                detailMessage = analysis.overallDisclaimer
                            )
                        } else {
                            // Never auto-save! Move to unconfirmed draft review state.
                            _uiState.value = FoodScannerUiState.Review(
                                image = image,
                                analysis = analysis.copy(isConfirmedByUser = false),
                                editableTitle = analysis.mealSummaryTitle,
                                selectedMealType = analysis.suggestedMealType,
                                items = analysis.items
                            )
                        }
                    },
                    onFailure = { error ->
                        handleAnalysisFailure(error, image)
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleAnalysisFailure(e, image)
            }
        }
    }

    /**
     * Exposed internally for deterministic JVM unit testing of AI response validation
     * and error state transitions without Android Bitmap/network dependencies.
     */
    internal fun applyPreparedImageForTest(image: PreparedFoodImage) {
        _uiState.value = FoodScannerUiState.Preview(image)
    }

    private fun handleAnalysisFailure(error: Throwable, image: PreparedFoodImage) {
        if (error is CancellationException && error !is TimeoutCancellationException) {
            throw error
        }
        Log.e(TAG, "AI food analysis failed", error)
        val type = when (error) {
            is TimeoutCancellationException -> FoodScannerErrorType.TIMEOUT
            is FoodScanValidationError.EmptyResponse -> FoodScannerErrorType.EMPTY_RESPONSE
            is FoodScanValidationError.MalformedJson -> FoodScannerErrorType.MALFORMED_RESPONSE
            is FoodScanValidationError.MissingItems -> FoodScannerErrorType.NO_FOOD_DETECTED
            is FoodScanValidationError.OutOfRangeValue -> FoodScannerErrorType.OUT_OF_RANGE
            else -> FoodScannerErrorType.ANALYSIS_FAILED
        }
        _uiState.value = FoodScannerUiState.Error(
            type = type,
            image = image,
            detailMessage = error.localizedMessage
        )
    }

    fun updateMealTitle(newTitle: String) {
        _uiState.update { state ->
            if (state is FoodScannerUiState.Review) {
                state.copy(editableTitle = newTitle.take(80))
            } else state
        }
    }

    fun updateMealType(mealType: MealType) {
        _uiState.update { state ->
            if (state is FoodScannerUiState.Review) {
                state.copy(selectedMealType = mealType)
            } else state
        }
    }

    fun updateUserNote(note: String) {
        _uiState.update { state ->
            if (state is FoodScannerUiState.Review) {
                state.copy(userNote = note.take(120))
            } else state
        }
    }

    fun updateServingMultiplier(itemId: String, multiplier: Double) {
        val safeMult = multiplier.coerceIn(0.1, 20.0)
        _uiState.update { state ->
            if (state is FoodScannerUiState.Review) {
                state.copy(
                    items = state.items.map { item ->
                        if (item.id == itemId) {
                            item.copy(servingMultiplier = safeMult, isManuallyEdited = true)
                        } else item
                    }
                )
            } else state
        }
    }

    fun toggleItemRejected(itemId: String) {
        _uiState.update { state ->
            if (state is FoodScannerUiState.Review) {
                state.copy(
                    items = state.items.map { item ->
                        if (item.id == itemId) item.copy(rejected = !item.rejected) else item
                    }
                )
            } else state
        }
    }

    fun saveEditedItem(updated: ScannedFoodItem) {
        _uiState.update { state ->
            if (state is FoodScannerUiState.Review) {
                val cleanItem = updated.copy(
                    name = updated.name.trim().take(60),
                    servingSize = updated.servingSize.trim().take(80),
                    isManuallyEdited = true,
                    // Reset range when user explicitly supplies manual numbers
                    calorieRangeMin = null,
                    calorieRangeMax = null,
                    uncertainty = UncertaintyLevel.LOW
                )
                val exists = state.items.any { it.id == cleanItem.id }
                val newList = if (exists) {
                    state.items.map { if (it.id == cleanItem.id) cleanItem else it }
                } else {
                    state.items + cleanItem
                }
                state.copy(items = newList)
            } else state
        }
    }

    fun confirmAndSaveMeal() {
        val current = _uiState.value as? FoodScannerUiState.Review ?: return
        if (current.isSaving) return

        val cleanTitle = current.editableTitle.trim()
        if (!FoodScanValidation.canConfirmMeal(cleanTitle, current.items)) {
            _uiState.value = FoodScannerUiState.Error(
                type = FoodScannerErrorType.VALIDATION,
                image = current.image
            )
            return
        }

        val confirmedAnalysis = current.analysis.copy(
            items = current.items,
            isConfirmedByUser = true
        )
        val totals = confirmedAnalysis.computeActiveTotals()
        val note = FoodScanValidation.buildConfirmationNote(
            items = current.items,
            overallUncertainty = current.analysis.overallUncertainty,
            userNote = current.userNote
        )

        viewModelScope.launch {
            _uiState.value = current.copy(isSaving = true)
            val saveResult = mealWriter.saveConfirmedMeal(
                title = cleanTitle,
                mealType = current.selectedMealType,
                calories = totals.approximateCalories,
                proteinGrams = totals.proteinGrams,
                carbsGrams = totals.carbsGrams,
                fatGrams = totals.fatGrams,
                fiberGrams = totals.fiberGrams,
                servingSize = totals.servingSummary.ifBlank { null },
                note = note
            )
            saveResult.fold(
                onSuccess = { savedId ->
                    cleanupTempCaptureFile()
                    _uiState.value = FoodScannerUiState.Saved(
                        mealTitle = cleanTitle,
                        savedOfflineGuest = isGuest,
                        mealId = savedId
                    )
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to save confirmed meal to Room", error)
                    _uiState.value = current.copy(isSaving = false)
                }
            )
        }
    }

    fun resetToIdle() {
        cleanupTempCaptureFile()
        _uiState.value = FoodScannerUiState.Idle
    }

    override fun onCleared() {
        cleanupTempCaptureFile()
        super.onCleared()
    }
}
