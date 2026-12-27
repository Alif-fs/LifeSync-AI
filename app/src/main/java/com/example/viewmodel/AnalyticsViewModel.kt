package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.analytics.AnalyticsExporter
import com.example.data.analytics.AnalyticsRangePreset
import com.example.data.analytics.AnalyticsReportSnapshot
import com.example.data.analytics.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AnalyticsViewModel"

sealed interface AnalyticsExportState {
    data object Idle : AnalyticsExportState
    data class Exporting(val format: ExportFormat) : AnalyticsExportState
    data class Success(val format: ExportFormat) : AnalyticsExportState
    data class Error(val message: String) : AnalyticsExportState
}

data class AnalyticsControlState(
    val preset: AnalyticsRangePreset = AnalyticsRangePreset.WEEKLY,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val calendarMonthOffset: Int = 0,
    val selectedDayMillis: Long? = null,
    val exportState: AnalyticsExportState = AnalyticsExportState.Idle
)

class AnalyticsViewModel : ViewModel() {

    private val _state = MutableStateFlow(AnalyticsControlState())
    val state: StateFlow<AnalyticsControlState> = _state.asStateFlow()

    fun selectPreset(preset: AnalyticsRangePreset) {
        _state.update { it.copy(preset = preset) }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _state.update {
            it.copy(
                preset = AnalyticsRangePreset.CUSTOM,
                customStartMillis = minOf(startMillis, endMillis),
                customEndMillis = maxOf(startMillis, endMillis)
            )
        }
    }

    fun shiftCalendarMonth(delta: Int) {
        _state.update {
            it.copy(
                calendarMonthOffset = (it.calendarMonthOffset + delta).coerceIn(-24, 1),
                selectedDayMillis = null
            )
        }
    }

    fun selectCalendarDay(dayStartMillis: Long?) {
        _state.update { it.copy(selectedDayMillis = dayStartMillis) }
    }

    fun exportSnapshot(
        context: Context,
        uri: Uri,
        snapshot: AnalyticsReportSnapshot,
        format: ExportFormat,
        writeErrorFallback: String
    ) {
        viewModelScope.launch {
            _state.update { it.copy(exportState = AnalyticsExportState.Exporting(format)) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = when (format) {
                        ExportFormat.CSV -> AnalyticsExporter.toCsv(snapshot)
                        ExportFormat.JSON -> AnalyticsExporter.toJson(snapshot)
                    }
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error(writeErrorFallback)
                }
            }
            result.fold(
                onSuccess = {
                    _state.update { it.copy(exportState = AnalyticsExportState.Success(format)) }
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to export ${format.name}", error)
                    _state.update {
                        it.copy(
                            exportState = AnalyticsExportState.Error(
                                error.localizedMessage ?: writeErrorFallback
                            )
                        )
                    }
                }
            )
        }
    }

    fun clearExportState() {
        _state.update { it.copy(exportState = AnalyticsExportState.Idle) }
    }
}
