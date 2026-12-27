package com.example.data.wearsync

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.LifeSyncDatabase
import com.example.data.repository.SyncQueueRepository
import com.example.data.sync.SyncBackoffPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Coordinates durable outbound Phone->Watch queue entries (with UUID deduplication, retries,
 * backoff, and ACK-driven clearance) as well as duplicate detection for inbound Watch->Phone IDs.
 */
class SyncQueueManager(
    context: Context,
    private val localDb: LifeSyncDatabase,
    val cloudSyncQueue: SyncQueueRepository = SyncQueueRepository(localDb)
) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()

    private val _outboundWatchItems = MutableStateFlow(loadOutboundQueue())
    val outboundWatchItems: StateFlow<List<OutboundWatchItem>> = _outboundWatchItems.asStateFlow()

    private val _pendingWatchOutboundCount = MutableStateFlow(_outboundWatchItems.value.size)
    val pendingWatchOutboundCount: StateFlow<Int> = _pendingWatchOutboundCount.asStateFlow()

    private val _receivedWatchCount = MutableStateFlow(prefs.getInt(KEY_RECEIVED_COUNT, 0))
    val receivedWatchCount: StateFlow<Int> = _receivedWatchCount.asStateFlow()

    private val _duplicateBlockedCount = MutableStateFlow(prefs.getInt(KEY_DUPLICATE_BLOCKED_COUNT, 0))
    val duplicateBlockedCount: StateFlow<Int> = _duplicateBlockedCount.asStateFlow()

    fun isInboundRecordAlreadyProcessed(entityType: String, entityId: String): Boolean {
        val key = "$entityType:$entityId"
        return synchronized(lock) {
            loadProcessedIds().contains(key)
        }
    }

    fun markInboundRecordProcessed(entityType: String, entityId: String) {
        val key = "$entityType:$entityId"
        synchronized(lock) {
            val current = loadProcessedIds().toMutableList()
            if (!current.contains(key)) {
                current.add(0, key)
                val bounded = current.take(MAX_PROCESSED_IDS)
                val json = JSONArray(bounded).toString()
                val nextReceived = prefs.getInt(KEY_RECEIVED_COUNT, 0) + 1
                prefs.edit()
                    .putString(KEY_PROCESSED_IDS, json)
                    .putInt(KEY_RECEIVED_COUNT, nextReceived)
                    .apply()
                _receivedWatchCount.value = nextReceived
            }
        }
    }

    fun recordDuplicateBlocked() {
        synchronized(lock) {
            val next = prefs.getInt(KEY_DUPLICATE_BLOCKED_COUNT, 0) + 1
            prefs.edit().putInt(KEY_DUPLICATE_BLOCKED_COUNT, next).apply()
            _duplicateBlockedCount.value = next
        }
    }

    fun enqueueOutboundToWatch(item: OutboundWatchItem) {
        synchronized(lock) {
            val current = loadOutboundQueue().toMutableList()
            // Deduplicate settings updates on the same path, keeping latest payload & unique recordId
            val idx = current.indexOfFirst {
                it.recordId == item.recordId ||
                    (it.path == WearSyncProtocol.PATH_SETTINGS_SYNC && item.path == WearSyncProtocol.PATH_SETTINGS_SYNC)
            }
            if (idx >= 0) {
                current[idx] = item
            } else {
                current.add(item)
            }
            saveOutboundQueue(current)
        }
    }

    fun getEligibleOutboundWatchItems(nowMillis: Long = System.currentTimeMillis()): List<OutboundWatchItem> {
        return synchronized(lock) {
            loadOutboundQueue().filter {
                it.retryCount < SyncBackoffPolicy.DEFAULT_MAX_RETRIES &&
                    it.nextRetryAtMillis <= nowMillis
            }
        }
    }

    fun acknowledgeOutboundItem(recordId: String): Boolean {
        return synchronized(lock) {
            val current = loadOutboundQueue().toMutableList()
            val removed = current.removeAll { it.recordId == recordId }
            if (removed) {
                saveOutboundQueue(current)
            }
            removed
        }
    }

    fun markOutboundFailed(
        recordId: String,
        errorMessage: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        synchronized(lock) {
            val current = loadOutboundQueue().toMutableList()
            val idx = current.indexOfFirst { it.recordId == recordId }
            if (idx >= 0) {
                val old = current[idx]
                val nextRetry = old.retryCount + 1
                current[idx] = old.copy(
                    retryCount = nextRetry,
                    nextRetryAtMillis = SyncBackoffPolicy.computeNextRetryAtMillis(nowMillis, nextRetry),
                    lastError = errorMessage?.take(200)
                )
                saveOutboundQueue(current)
            }
        }
    }

    fun resetOutboundRetries() {
        synchronized(lock) {
            val reset = loadOutboundQueue().map {
                it.copy(retryCount = 0, nextRetryAtMillis = 0L, lastError = null)
            }
            saveOutboundQueue(reset)
        }
    }

    private fun loadProcessedIds(): List<String> {
        val raw = prefs.getString(KEY_PROCESSED_IDS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadOutboundQueue(): List<OutboundWatchItem> {
        val raw = prefs.getString(KEY_OUTBOUND_QUEUE, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        OutboundWatchItem(
                            recordId = obj.getString("recordId"),
                            path = obj.getString("path"),
                            payloadJson = obj.getString("payloadJson"),
                            originalTimestampMillis = obj.getLong("originalTimestampMillis"),
                            retryCount = obj.optInt("retryCount", 0),
                            nextRetryAtMillis = obj.optLong("nextRetryAtMillis", 0L),
                            lastError = obj.optString("lastError").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveOutboundQueue(items: List<OutboundWatchItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("recordId", item.recordId)
                    put("path", item.path)
                    put("payloadJson", item.payloadJson)
                    put("originalTimestampMillis", item.originalTimestampMillis)
                    put("retryCount", item.retryCount)
                    put("nextRetryAtMillis", item.nextRetryAtMillis)
                    if (item.lastError != null) put("lastError", item.lastError)
                }
            )
        }
        prefs.edit().putString(KEY_OUTBOUND_QUEUE, arr.toString()).apply()
        _outboundWatchItems.value = items
        _pendingWatchOutboundCount.value = items.size
    }

    companion object {
        private const val PREFS_NAME = "lifesync_two_way_wear_sync_queue"
        private const val KEY_PROCESSED_IDS = "processed_inbound_ids"
        private const val KEY_OUTBOUND_QUEUE = "outbound_watch_queue"
        private const val KEY_RECEIVED_COUNT = "received_watch_count"
        private const val KEY_DUPLICATE_BLOCKED_COUNT = "duplicate_blocked_count"
        private const val MAX_PROCESSED_IDS = 1000
    }
}
