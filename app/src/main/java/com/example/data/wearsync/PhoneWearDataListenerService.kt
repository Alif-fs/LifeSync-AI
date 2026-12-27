package com.example.data.wearsync

import android.util.Log
import com.example.data.local.LifeSyncDatabase
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncScheduler
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Android phone listener receiving health records and ACKs from paired Wear OS watches
 * via the Wearable Data Layer API (both low-latency MessageClient and durable DataClient).
 */
class PhoneWearDataListenerService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun coordinator(): WearSyncCoordinator {
        return WearSyncCoordinator.getOrCreate(
            context = applicationContext,
            localDb = LifeSyncDatabase.getInstance(applicationContext),
            networkMonitor = NetworkMonitor(applicationContext),
            syncScheduler = SyncScheduler(applicationContext)
        )
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        val raw = messageEvent.data.toString(Charsets.UTF_8)
        val coord = coordinator()
        when (messageEvent.path) {
            WearSyncProtocol.PATH_SYNC_BATCH -> {
                val envelope = WatchHealthEnvelope.fromJson(raw)
                if (envelope == null) {
                    Log.w(TAG, "Ignoring invalid watch envelope message")
                    return
                }
                scope.launch {
                    coord.watchToPhoneRepository.handleIncomingEnvelope(envelope, messageEvent.sourceNodeId)
                }
            }
            WearSyncProtocol.PATH_SETTINGS_ACK -> {
                coord.phoneToWatchRepository.handleSettingsAck(raw)
            }
            WearSyncProtocol.PATH_PING -> {
                scope.launch {
                    coord.phoneToWatchRepository.flushPendingToWatch()
                }
            }
        }
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val coord = coordinator()
        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val uri = event.dataItem.uri
            val path = uri.path ?: continue
            if (path.startsWith(WearSyncProtocol.PATH_SYNC_BATCH)) {
                val map = DataMapItem.fromDataItem(event.dataItem).dataMap
                val envelope = WatchHealthEnvelope(
                    queueId = map.getString(WearSyncProtocol.KEY_QUEUE_ID).orEmpty(),
                    entityType = map.getString(WearSyncProtocol.KEY_ENTITY_TYPE).orEmpty().uppercase(),
                    entityId = map.getString(WearSyncProtocol.KEY_ENTITY_ID).orEmpty(),
                    operation = map.getString(WearSyncProtocol.KEY_OPERATION).orEmpty().ifBlank { WearSyncProtocol.OP_UPSERT },
                    payloadJson = map.getString(WearSyncProtocol.KEY_PAYLOAD_JSON).orEmpty().ifBlank { "{}" },
                    originalTimestampMillis = map.getLong(WearSyncProtocol.KEY_ORIGINAL_TIMESTAMP, System.currentTimeMillis())
                )
                if (envelope.entityType.isNotBlank() && envelope.entityId.isNotBlank()) {
                    val sourceNodeId = uri.host
                    scope.launch {
                        coord.watchToPhoneRepository.handleIncomingEnvelope(envelope, sourceNodeId)
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "PhoneWearListener"
    }
}
