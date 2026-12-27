package com.example.data.wearsync

import android.util.Log
import com.example.core.preferences.UserPreferences
import org.json.JSONObject
import java.util.UUID

data class WatchDeliverySummary(
    val attempted: Int,
    val sent: Int,
    val failed: Int,
    val linkStatus: DeviceLinkStatus
)

/**
 * Reliable Phone -> Watch repository for selected settings and sleep summaries.
 * Every outbound update is persisted locally with a unique recordId before transport and is
 * removed only when the watch acknowledges receipt via /lifesync/settings/ack.
 */
class PhoneToWatchRepository(
    private val connectionManager: DeviceConnectionManager,
    private val queueManager: SyncQueueManager,
    private val statusManager: SyncStatusManager,
    private val transport: WearTransport
) {
    suspend fun enqueueAndSendSettings(
        preferences: UserPreferences,
        dailyStepGoal: Long = 8000L,
        dailyWaterGoalMl: Int = 2500,
        updatedAtMillis: Long = System.currentTimeMillis(),
        recordId: String = UUID.randomUUID().toString()
    ): WatchDeliverySummary {
        val payload = PhoneSettingsPayload(
            recordId = recordId,
            themeMode = preferences.themeMode.name,
            preferredLanguage = preferences.language.tag,
            unitSystem = preferences.unitSystem.name,
            dailyStepGoal = dailyStepGoal,
            dailyWaterGoalMl = dailyWaterGoalMl,
            updatedAtMillis = updatedAtMillis
        )
        queueManager.enqueueOutboundToWatch(
            OutboundWatchItem(
                recordId = recordId,
                path = WearSyncProtocol.PATH_SETTINGS_SYNC,
                payloadJson = payload.toJson(),
                originalTimestampMillis = updatedAtMillis
            )
        )
        statusManager.updateCounts(pendingToWatch = queueManager.pendingWatchOutboundCount.value)
        return flushPendingToWatch()
    }

    suspend fun enqueueAndSendSleepSummary(
        id: String,
        startMillis: Long,
        endMillis: Long,
        durationMinutes: Int,
        deepMinutes: Int? = null,
        lightMinutes: Int? = null,
        remMinutes: Int? = null,
        awakeMinutes: Int? = null,
        source: String = "Phone companion"
    ): WatchDeliverySummary {
        val payloadJson = JSONObject().apply {
            put("id", id)
            put("startMillis", startMillis)
            put("endMillis", endMillis)
            put("durationMinutes", durationMinutes)
            if (deepMinutes != null) put("deepMinutes", deepMinutes)
            if (lightMinutes != null) put("lightMinutes", lightMinutes)
            if (remMinutes != null) put("remMinutes", remMinutes)
            if (awakeMinutes != null) put("awakeMinutes", awakeMinutes)
            put("source", source)
        }.toString()

        queueManager.enqueueOutboundToWatch(
            OutboundWatchItem(
                recordId = id,
                path = WearSyncProtocol.PATH_SLEEP_SUMMARY,
                payloadJson = payloadJson,
                originalTimestampMillis = endMillis
            )
        )
        statusManager.updateCounts(pendingToWatch = queueManager.pendingWatchOutboundCount.value)
        return flushPendingToWatch()
    }

    suspend fun flushPendingToWatch(nowMillis: Long = System.currentTimeMillis()): WatchDeliverySummary {
        val conn = connectionManager.refreshConnection()
        statusManager.updateConnection(conn)

        val eligible = queueManager.getEligibleOutboundWatchItems(nowMillis)
        if (conn.status != DeviceLinkStatus.CONNECTED || conn.connectedNodeId == null) {
            val msg = when (conn.status) {
                DeviceLinkStatus.BLUETOOTH_UNAVAILABLE -> "Bluetooth unavailable; watch updates queued"
                DeviceLinkStatus.DATA_LAYER_UNAVAILABLE -> "Data Layer unavailable; watch updates queued"
                else -> "Watch disconnected; updates queued locally"
            }
            statusManager.setMessage(msg)
            return WatchDeliverySummary(
                attempted = 0,
                sent = 0,
                failed = 0,
                linkStatus = conn.status
            )
        }

        if (eligible.isEmpty()) {
            return WatchDeliverySummary(attempted = 0, sent = 0, failed = 0, linkStatus = conn.status)
        }

        var sent = 0
        var failed = 0
        for (item in eligible) {
            val dataPath = "${item.path}/${item.recordId}"
            val dataResult = transport.putDataItem(
                path = dataPath,
                recordId = item.recordId,
                payloadJson = item.payloadJson,
                timestampMillis = item.originalTimestampMillis
            )
            val msgResult = transport.sendMessage(
                nodeId = conn.connectedNodeId,
                path = item.path,
                payloadBytes = item.payloadJson.toByteArray(Charsets.UTF_8)
            )
            if (dataResult.isSuccess || msgResult.isSuccess) {
                sent++
                // Keep item in queue until watch sends /lifesync/settings/ack (or ACK arrives).
            } else {
                failed++
                val err = msgResult.exceptionOrNull()?.localizedMessage
                    ?: dataResult.exceptionOrNull()?.localizedMessage
                    ?: "Failed to send to watch"
                queueManager.markOutboundFailed(item.recordId, err, nowMillis)
                Log.w(TAG, "Outbound watch transfer failed for ${item.recordId}: $err")
            }
        }

        statusManager.updateCounts(pendingToWatch = queueManager.pendingWatchOutboundCount.value)
        statusManager.setMessage(
            if (failed == 0) "Sent $sent update(s); awaiting watch acknowledgment"
            else "Sent $sent, $failed queued for retry"
        )
        return WatchDeliverySummary(
            attempted = eligible.size,
            sent = sent,
            failed = failed,
            linkStatus = conn.status
        )
    }

    fun handleSettingsAck(rawAckJson: String): Boolean {
        return try {
            val obj = JSONObject(rawAckJson)
            val recordId = obj.optString(WearSyncProtocol.KEY_RECORD_ID).ifBlank {
                obj.optString(WearSyncProtocol.KEY_QUEUE_ID)
            }
            if (recordId.isBlank()) return false
            val removed = queueManager.acknowledgeOutboundItem(recordId)
            statusManager.updateCounts(pendingToWatch = queueManager.pendingWatchOutboundCount.value)
            if (removed) {
                statusManager.recordWatchAck(message = "Watch acknowledged settings update")
            }
            removed
        } catch (e: Exception) {
            Log.w(TAG, "Ignoring malformed settings ACK", e)
            false
        }
    }

    companion object {
        private const val TAG = "PhoneToWatchRepo"
    }
}
