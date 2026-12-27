package com.example.data.wearsync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TwoWaySyncStatus(
    val watchConnection: DeviceConnectionState = DeviceConnectionState(),
    val isInternetAvailable: Boolean = false,
    val isSyncingNow: Boolean = false,
    val pendingToWatchCount: Int = 0,
    val pendingToCloudCount: Int = 0,
    val failedToCloudCount: Int = 0,
    val receivedFromWatchCount: Int = 0,
    val duplicatesBlockedCount: Int = 0,
    val lastWatchAckAtMillis: Long? = null,
    val lastMessage: String? = null
)

/**
 * Single observable source of truth for two-way Android <-> Wear OS <-> Firebase sync state.
 */
class SyncStatusManager {
    private val _status = MutableStateFlow(TwoWaySyncStatus())
    val status: StateFlow<TwoWaySyncStatus> = _status.asStateFlow()

    fun updateConnection(connection: DeviceConnectionState) {
        _status.value = _status.value.copy(watchConnection = connection)
    }

    fun updateInternet(isOnline: Boolean) {
        _status.value = _status.value.copy(isInternetAvailable = isOnline)
    }

    fun updateSyncing(syncing: Boolean, message: String? = _status.value.lastMessage) {
        _status.value = _status.value.copy(isSyncingNow = syncing, lastMessage = message)
    }

    fun updateCounts(
        pendingToWatch: Int = _status.value.pendingToWatchCount,
        pendingToCloud: Int = _status.value.pendingToCloudCount,
        failedToCloud: Int = _status.value.failedToCloudCount,
        receivedFromWatch: Int = _status.value.receivedFromWatchCount,
        duplicatesBlocked: Int = _status.value.duplicatesBlockedCount
    ) {
        _status.value = _status.value.copy(
            pendingToWatchCount = pendingToWatch,
            pendingToCloudCount = pendingToCloud,
            failedToCloudCount = failedToCloud,
            receivedFromWatchCount = receivedFromWatch,
            duplicatesBlockedCount = duplicatesBlocked
        )
    }

    fun recordWatchAck(timestampMillis: Long = System.currentTimeMillis(), message: String? = null) {
        _status.value = _status.value.copy(
            lastWatchAckAtMillis = timestampMillis,
            lastMessage = message ?: _status.value.lastMessage
        )
    }

    fun setMessage(message: String?) {
        _status.value = _status.value.copy(lastMessage = message)
    }
}
