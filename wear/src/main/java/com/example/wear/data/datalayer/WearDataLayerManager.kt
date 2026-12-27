package com.example.wear.data.datalayer

import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.example.wear.data.local.WearPreferencesRepository
import com.example.wear.data.local.WearSyncQueueRepository
import com.example.wear.data.local.WearSyncStatus
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

private const val TAG = "WearDataLayerManager"

enum class PhoneConnectionStatus {
    CHECKING,
    CONNECTED,
    DISCONNECTED
}

data class ConnectionState(
    val status: PhoneConnectionStatus = PhoneConnectionStatus.DISCONNECTED,
    val phoneNodeId: String? = null,
    val phoneNodeName: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null
)

data class SyncBatchResult(
    val attemptedCount: Int,
    val queuedToDataLayerCount: Int,
    val failedCount: Int,
    val phoneReachable: Boolean,
    val errorMessage: String? = null
)

class WearDataLayerManager(
    private val context: Context,
    private val syncQueue: WearSyncQueueRepository,
    private val preferences: WearPreferencesRepository
) {
    private val nodeClient by lazy { Wearable.getNodeClient(context) }
    private val capabilityClient by lazy { Wearable.getCapabilityClient(context) }
    private val messageClient by lazy { Wearable.getMessageClient(context) }
    private val dataClient by lazy { Wearable.getDataClient(context) }

    private val _connectionState = MutableStateFlow(ConnectionState())
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private fun isBluetoothEnabled(): Boolean {
        return try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                ?: return false
            val adapter = manager.adapter ?: return false
            adapter.isEnabled
        } catch (_: SecurityException) {
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun refreshConnectionStatus(): ConnectionState {
        _connectionState.value = _connectionState.value.copy(status = PhoneConnectionStatus.CHECKING)
        if (!isBluetoothEnabled()) {
            val btOff = ConnectionState(
                status = PhoneConnectionStatus.DISCONNECTED,
                isSyncing = false,
                lastSyncMessage = "Bluetooth unavailable or turned off."
            )
            _connectionState.value = btOff
            return btOff
        }

        return try {
            val capInfo = runCatching {
                capabilityClient.getCapability(
                    DataLayerConstants.CAPABILITY_PHONE_APP,
                    CapabilityClient.FILTER_REACHABLE
                ).await()
            }.getOrNull()

            val targetNode = capInfo?.nodes?.firstOrNull { it.isNearby }
                ?: capInfo?.nodes?.firstOrNull()
                ?: runCatching { nodeClient.connectedNodes.await() }.getOrNull()
                    ?.let { nodes -> nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull() }

            val updated = if (targetNode != null) {
                preferences.updateSyncMetadata(
                    lastSyncedAtMillis = null,
                    nodeId = targetNode.id,
                    nodeName = targetNode.displayName
                )
                ConnectionState(
                    status = PhoneConnectionStatus.CONNECTED,
                    phoneNodeId = targetNode.id,
                    phoneNodeName = targetNode.displayName,
                    isSyncing = _connectionState.value.isSyncing,
                    lastSyncMessage = _connectionState.value.lastSyncMessage
                )
            } else {
                ConnectionState(
                    status = PhoneConnectionStatus.DISCONNECTED,
                    phoneNodeId = null,
                    phoneNodeName = null,
                    isSyncing = _connectionState.value.isSyncing,
                    lastSyncMessage = "No paired phone reachable right now."
                )
            }
            _connectionState.value = updated
            updated
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query Wearable Data Layer nodes", e)
            val fallback = ConnectionState(
                status = PhoneConnectionStatus.DISCONNECTED,
                isSyncing = false,
                lastSyncMessage = "Wearable Data Layer unavailable."
            )
            _connectionState.value = fallback
            fallback
        }
    }

    /**
     * Pushes eligible queued records to the phone using deterministic UUID paths.
     * Items stay queued (IN_PROGRESS / PENDING) until the phone replies with /lifesync/sync/ack
     * so records are never lost if the connection drops mid-transfer.
     */
    suspend fun syncPendingQueue(): SyncBatchResult {
        val conn = refreshConnectionStatus()
        if (conn.status != PhoneConnectionStatus.CONNECTED || conn.phoneNodeId == null) {
            return SyncBatchResult(
                attemptedCount = 0,
                queuedToDataLayerCount = 0,
                failedCount = 0,
                phoneReachable = false,
                errorMessage = conn.lastSyncMessage ?: "Phone not reachable. Records remain saved offline."
            )
        }

        val jobs = syncQueue.getEligibleJobs()
        if (jobs.isEmpty()) {
            _connectionState.value = _connectionState.value.copy(
                isSyncing = false,
                lastSyncMessage = "No pending records."
            )
            return SyncBatchResult(
                attemptedCount = 0,
                queuedToDataLayerCount = 0,
                failedCount = 0,
                phoneReachable = true
            )
        }

        _connectionState.value = _connectionState.value.copy(isSyncing = true, lastSyncMessage = null)
        var sent = 0
        var failed = 0
        var lastError: String? = null

        for (job in jobs) {
            syncQueue.markInProgress(job.queueId)
            try {
                val itemPath = "${DataLayerConstants.PATH_SYNC_BATCH}/${job.entityType.lowercase()}/${job.entityId}"
                val request = PutDataMapRequest.create(itemPath).apply {
                    dataMap.putString(DataLayerConstants.KEY_QUEUE_ID, job.queueId)
                    dataMap.putString(DataLayerConstants.KEY_ENTITY_TYPE, job.entityType)
                    dataMap.putString(DataLayerConstants.KEY_ENTITY_ID, job.entityId)
                    dataMap.putString(DataLayerConstants.KEY_OPERATION, job.operation)
                    dataMap.putString(DataLayerConstants.KEY_PAYLOAD_JSON, job.payloadJson)
                    dataMap.putLong(DataLayerConstants.KEY_ORIGINAL_TIMESTAMP, job.originalTimestampMillis)
                }.asPutDataRequest().setUrgent()
                dataClient.putDataItem(request).await()

                val envelope = JSONObject().apply {
                    put(DataLayerConstants.KEY_QUEUE_ID, job.queueId)
                    put(DataLayerConstants.KEY_ENTITY_TYPE, job.entityType)
                    put(DataLayerConstants.KEY_ENTITY_ID, job.entityId)
                    put(DataLayerConstants.KEY_OPERATION, job.operation)
                    put(DataLayerConstants.KEY_ORIGINAL_TIMESTAMP, job.originalTimestampMillis)
                    put(DataLayerConstants.KEY_PAYLOAD_JSON, job.payloadJson)
                }.toString().toByteArray(Charsets.UTF_8)
                messageClient.sendMessage(conn.phoneNodeId, DataLayerConstants.PATH_SYNC_BATCH, envelope).await()
                sent++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed++
                lastError = e.localizedMessage ?: "Data Layer transfer failed"
                syncQueue.markFailed(job, lastError)
                Log.w(TAG, "Failed to sync queue item ${job.queueId}", e)
            }
        }

        val summaryMsg = when {
            failed == 0 -> "Sent $sent item(s); awaiting phone ACK."
            else -> "Sent $sent, $failed queued for retry."
        }
        _connectionState.value = _connectionState.value.copy(
            isSyncing = false,
            lastSyncMessage = summaryMsg
        )

        return SyncBatchResult(
            attemptedCount = jobs.size,
            queuedToDataLayerCount = sent,
            failedCount = failed,
            phoneReachable = true,
            errorMessage = lastError
        )
    }

    suspend fun sendSettingsAck(sourceNodeId: String?, recordId: String) {
        if (sourceNodeId.isNullOrBlank() || recordId.isBlank()) return
        try {
            val ack = JSONObject().apply {
                put(DataLayerConstants.KEY_RECORD_ID, recordId)
                put(DataLayerConstants.KEY_STATUS, WearSyncStatus.SYNCED)
            }.toString().toByteArray(Charsets.UTF_8)
            messageClient.sendMessage(sourceNodeId, DataLayerConstants.PATH_SETTINGS_ACK, ack).await()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to send settings ACK for $recordId", e)
        }
    }

    fun recordPhoneAck(message: String) {
        _connectionState.value = _connectionState.value.copy(lastSyncMessage = message)
    }
}
