package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.healthconnect.HealthConnectMetricSnapshot
import com.example.data.healthconnect.MetricReadState
import com.example.data.healthconnect.UnifiedHealthRecord
import com.example.data.repository.UnifiedHealthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthConnectUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val grantedPermissions: Set<String> = emptySet(),
    val deniedMetrics: Set<HealthConnectMetric> = emptySet(),
    val isLoading: Boolean = false,
    val snapshots: Map<HealthConnectMetric, HealthConnectMetricSnapshot> = emptyMap(),
    val importedRecords: List<UnifiedHealthRecord> = emptyList(),
    val pendingMetricRequest: HealthConnectMetric? = null
) {
    val grantedCount: Int
        get() = HealthConnectMetric.entries.count { grantedPermissions.contains(it.permissionName) }
}

class HealthConnectViewModel(
    private val unifiedHealthRepository: UnifiedHealthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HealthConnectUiState(
            availability = unifiedHealthRepository.checkHealthConnectAvailability()
        )
    )
    val uiState: StateFlow<HealthConnectUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndRecords()
    }

    fun refreshPermissionsAndRecords() {
        viewModelScope.launch {
            val availability = unifiedHealthRepository.checkHealthConnectAvailability()
            if (availability != HealthConnectAvailability.AVAILABLE) {
                val unavailableSnapshots = HealthConnectMetric.entries.associateWith { metric ->
                    HealthConnectMetricSnapshot(metric = metric, state = MetricReadState.UNAVAILABLE)
                }
                _uiState.update {
                    it.copy(
                        availability = availability,
                        grantedPermissions = emptySet(),
                        snapshots = unavailableSnapshots,
                        importedRecords = emptyList(),
                        isLoading = false
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(availability = availability, isLoading = true) }
            val granted = unifiedHealthRepository.getGrantedHealthConnectPermissions()
            // Clear denied flag for any metric the user later granted in Health Connect Settings
            val stillDenied = _uiState.value.deniedMetrics.filterNot {
                granted.contains(it.permissionName)
            }.toSet()
            val bundle = unifiedHealthRepository.readHealthConnectBundle(granted, stillDenied)
            _uiState.update {
                it.copy(
                    availability = availability,
                    grantedPermissions = granted,
                    deniedMetrics = stillDenied,
                    snapshots = bundle.snapshots,
                    importedRecords = bundle.records,
                    isLoading = false
                )
            }
        }
    }

    fun markPermissionRequestStarted(metric: HealthConnectMetric) {
        _uiState.update { it.copy(pendingMetricRequest = metric) }
    }

    fun onPermissionResult(grantedPermissionsFromLauncher: Set<String>) {
        val pendingMetric = _uiState.value.pendingMetricRequest
        val updatedDenied = _uiState.value.deniedMetrics.toMutableSet()
        if (pendingMetric != null) {
            if (grantedPermissionsFromLauncher.contains(pendingMetric.permissionName)) {
                updatedDenied.remove(pendingMetric)
            } else {
                updatedDenied.add(pendingMetric)
            }
        }
        _uiState.update {
            it.copy(
                pendingMetricRequest = null,
                deniedMetrics = updatedDenied
            )
        }
        refreshPermissionsAndRecords()
    }
}
