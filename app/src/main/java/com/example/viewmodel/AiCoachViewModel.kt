package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppLanguage
import com.example.data.ai.AiCoachRepository
import com.example.data.ai.CoachAiClient
import com.example.data.ai.CoachChatTurn
import com.example.data.ai.CoachDataScope
import com.example.data.ai.CoachTopic
import com.example.data.ai.CoachValidationErrorCode
import com.example.data.ai.CoachValidationException
import com.example.data.local.entity.AiMessageEntity
import com.example.data.repository.LifeSyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiCoachViewModel"

sealed interface CoachGenerationState {
    data object Idle : CoachGenerationState
    data object Loading : CoachGenerationState
    data object Validating : CoachGenerationState
    data class Error(
        val message: String,
        val isTimeout: Boolean = false,
        val isSafetyBlocked: Boolean = false,
        val validationCode: CoachValidationErrorCode? = null
    ) : CoachGenerationState
}

data class CoachErrorLabels(
    val timeout: String,
    val empty: String,
    val malformed: String,
    val safetyBlocked: String,
    val hallucinatedData: String,
    val offline: String,
    val generic: String
)

class AiCoachViewModel(
    private val userId: String,
    private val repository: LifeSyncRepository,
    private val aiClient: CoachAiClient = AiCoachRepository()
) : ViewModel() {

    val messages: StateFlow<List<AiMessageEntity>> =
        repository.observeAiMessages(userId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    private val _generationState = MutableStateFlow<CoachGenerationState>(CoachGenerationState.Idle)
    val generationState: StateFlow<CoachGenerationState> = _generationState.asStateFlow()

    private val _includeHealthConnect = MutableStateFlow(true)
    val includeHealthConnect: StateFlow<Boolean> = _includeHealthConnect.asStateFlow()

    fun setIncludeHealthConnect(include: Boolean) {
        _includeHealthConnect.value = include
    }

    fun sendMessage(
        text: String,
        requestedTopic: CoachTopic?,
        appLanguage: AppLanguage,
        dataScope: CoachDataScope,
        isOnline: Boolean,
        errorLabels: CoachErrorLabels
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (_generationState.value is CoachGenerationState.Loading ||
            _generationState.value is CoachGenerationState.Validating
        ) return

        if (!isOnline) {
            _generationState.value = CoachGenerationState.Error(message = errorLabels.offline)
            return
        }

        viewModelScope.launch {
            val historySnapshot = messages.value.map { CoachChatTurn(it.role, it.content) }
            val userMsg = AiMessageEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                role = "user",
                content = trimmed,
                createdAtMillis = System.currentTimeMillis()
            )
            repository.saveAiMessage(userMsg)
            _generationState.value = CoachGenerationState.Loading

            try {
                val result = aiClient.generateValidatedReply(
                    userMessage = trimmed,
                    requestedTopic = requestedTopic,
                    history = historySnapshot,
                    appLanguage = appLanguage,
                    dataScope = dataScope,
                    onStatusProgress = {
                        _generationState.value = CoachGenerationState.Validating
                    }
                )

                result.fold(
                    onSuccess = { structured ->
                        repository.saveAiMessage(
                            AiMessageEntity(
                                id = UUID.randomUUID().toString(),
                                userId = userId,
                                role = "model",
                                content = structured.toStorageJson(),
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                        _generationState.value = CoachGenerationState.Idle
                    },
                    onFailure = { error ->
                        when (error) {
                            is TimeoutCancellationException -> {
                                Log.e(TAG, "AI Coach timed out after fallback attempt", error)
                                _generationState.value = CoachGenerationState.Error(
                                    message = errorLabels.timeout,
                                    isTimeout = true
                                )
                            }
                            is CancellationException -> throw error
                            is CoachValidationException -> {
                                Log.w(TAG, "AI Coach response rejected by validator: ${error.code}", error)
                                val isSafety = error.code in setOf(
                                    CoachValidationErrorCode.SAFETY_DIAGNOSIS_BLOCKED,
                                    CoachValidationErrorCode.SAFETY_MEDICATION_BLOCKED,
                                    CoachValidationErrorCode.SAFETY_RESTRICTIVE_EATING_BLOCKED,
                                    CoachValidationErrorCode.SAFETY_EXCESSIVE_EXERCISE_BLOCKED
                                )
                                val msg = when (error.code) {
                                    CoachValidationErrorCode.EMPTY_RESPONSE -> errorLabels.empty
                                    CoachValidationErrorCode.MALFORMED_JSON,
                                    CoachValidationErrorCode.MISSING_REQUIRED_FIELD,
                                    CoachValidationErrorCode.INVALID_ENUM -> errorLabels.malformed
                                    CoachValidationErrorCode.HALLUCINATED_MEASURED_DATA -> errorLabels.hallucinatedData
                                    CoachValidationErrorCode.SAFETY_DIAGNOSIS_BLOCKED,
                                    CoachValidationErrorCode.SAFETY_MEDICATION_BLOCKED,
                                    CoachValidationErrorCode.SAFETY_RESTRICTIVE_EATING_BLOCKED,
                                    CoachValidationErrorCode.SAFETY_EXCESSIVE_EXERCISE_BLOCKED -> errorLabels.safetyBlocked
                                }
                                _generationState.value = CoachGenerationState.Error(
                                    message = msg,
                                    isSafetyBlocked = isSafety,
                                    validationCode = error.code
                                )
                            }
                            else -> {
                                Log.e(TAG, "AI Coach generation failed", error)
                                _generationState.value = CoachGenerationState.Error(
                                    message = error.localizedMessage ?: errorLabels.generic
                                )
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected AI Coach error", e)
                _generationState.value = CoachGenerationState.Error(
                    message = e.localizedMessage ?: errorLabels.generic
                )
            }
        }
    }

    fun dismissError() {
        if (_generationState.value is CoachGenerationState.Error) {
            _generationState.value = CoachGenerationState.Idle
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            repository.clearAiMessages(userId)
            _generationState.value = CoachGenerationState.Idle
        }
    }
}
