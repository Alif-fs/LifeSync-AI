package com.example.wear.data.datalayer

import android.util.Log
import com.example.wear.LifeSyncWearApp
import com.example.wear.data.local.WearDayKey
import com.example.wear.data.local.WearSleepSummaryEntity
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private const val TAG = "WearDataListener"

class WearDataListenerService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(messageEvent: MessageEvent) {
        val app = application as? LifeSyncWearApp ?: return
        val payload = messageEvent.data.toString(Charsets.UTF_8)
        when (messageEvent.path) {
            DataLayerConstants.PATH_SYNC_ACK -> {
                scope.launch { handleSyncAck(app, payload, messageEvent.sourceNodeId) }
            }
            DataLayerConstants.PATH_SETTINGS_SYNC -> {
                scope.launch { applySettingsAndAck(app, payload, messageEvent.sourceNodeId) }
            }
            DataLayerConstants.PATH_SLEEP_SUMMARY -> {
                scope.launch { persistSleepJson(app, payload) }
            }
            DataLayerConstants.PATH_HYDRATION_SYNC -> {
                scope.launch { persistHydrationJson(app, payload) }
            }
            DataLayerConstants.PATH_PING -> {
                scope.launch { app.dataLayerManager.refreshConnectionStatus() }
            }
        }
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val app = application as? LifeSyncWearApp ?: return
        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val uri = event.dataItem.uri
            val path = uri.path ?: continue
            val map = DataMapItem.fromDataItem(event.dataItem).dataMap
            val json = map.getString(DataLayerConstants.KEY_PAYLOAD_JSON) ?: continue
            when {
                path.startsWith(DataLayerConstants.PATH_SLEEP_SUMMARY) -> {
                    scope.launch { persistSleepJson(app, json) }
                }
                path.startsWith(DataLayerConstants.PATH_SETTINGS_SYNC) -> {
                    scope.launch { applySettingsAndAck(app, json, uri.host) }
                }
            }
        }
    }

    private suspend fun handleSyncAck(app: LifeSyncWearApp, rawJson: String, sourceNodeId: String) {
        try {
            val obj = JSONObject(rawJson)
            val queueId = obj.optString(DataLayerConstants.KEY_QUEUE_ID).takeIf { it.isNotBlank() }
            val entityType = obj.optString(DataLayerConstants.KEY_ENTITY_TYPE).takeIf { it.isNotBlank() }
            val entityId = obj.optString(DataLayerConstants.KEY_ENTITY_ID).takeIf { it.isNotBlank() }
            val cleared = app.syncQueueRepository.markCompletedByAck(queueId, entityType, entityId)
            app.preferencesRepository.updateSyncMetadata(
                lastSyncedAtMillis = System.currentTimeMillis(),
                nodeId = sourceNodeId,
                nodeName = null
            )
            if (cleared) {
                app.dataLayerManager.recordPhoneAck("Confirmed by phone")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Ignoring malformed sync ACK", e)
        }
    }

    private suspend fun applySettingsAndAck(
        app: LifeSyncWearApp,
        rawJson: String,
        sourceNodeId: String?
    ) {
        try {
            val obj = JSONObject(rawJson)
            val recordId = obj.optString(DataLayerConstants.KEY_RECORD_ID)
            val darkTheme = when (obj.optString("themeMode").uppercase()) {
                "LIGHT" -> false
                "DARK" -> true
                else -> null
            }
            val stepGoal = if (obj.has("dailyStepGoal") && !obj.isNull("dailyStepGoal")) {
                obj.optLong("dailyStepGoal")
            } else null
            val waterGoal = if (obj.has("dailyWaterGoalMl") && !obj.isNull("dailyWaterGoalMl")) {
                obj.optInt("dailyWaterGoalMl")
            } else null

            app.preferencesRepository.applyRemoteSettings(
                darkThemeEnabled = darkTheme,
                dailyStepGoal = stepGoal,
                dailyWaterGoalMl = waterGoal
            )
            if (recordId.isNotBlank()) {
                app.dataLayerManager.sendSettingsAck(sourceNodeId, recordId)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Ignoring malformed settings payload", e)
        }
    }

    private suspend fun persistSleepJson(app: LifeSyncWearApp, rawJson: String) {
        try {
            val obj = JSONObject(rawJson)
            val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
            val startMillis = obj.optLong("startMillis", 0L)
            val endMillis = obj.optLong("endMillis", 0L)
            val durationMinutes = obj.optInt("durationMinutes", 0)
            if (durationMinutes <= 0 || endMillis <= startMillis) return
            app.healthLocalRepository.upsertSleepSummaryFromSource(
                WearSleepSummaryEntity(
                    id = id,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    durationMinutes = durationMinutes,
                    deepMinutes = if (obj.has("deepMinutes") && !obj.isNull("deepMinutes")) obj.optInt("deepMinutes") else null,
                    lightMinutes = if (obj.has("lightMinutes") && !obj.isNull("lightMinutes")) obj.optInt("lightMinutes") else null,
                    remMinutes = if (obj.has("remMinutes") && !obj.isNull("remMinutes")) obj.optInt("remMinutes") else null,
                    awakeMinutes = if (obj.has("awakeMinutes") && !obj.isNull("awakeMinutes")) obj.optInt("awakeMinutes") else null,
                    source = obj.optString("source").ifBlank { "Phone companion" },
                    receivedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Ignoring malformed sleep summary payload", e)
        }
    }

    private suspend fun persistHydrationJson(app: LifeSyncWearApp, rawJson: String) {
        try {
            val obj = JSONObject(rawJson)
            val id = obj.optString("id").ifBlank { return }
            val amountMl = obj.optInt("amountMl", 0)
            if (amountMl <= 0) return
            app.healthLocalRepository.addHydrationEntry(
                amountMl = amountMl,
                dayKey = obj.optString("dayKey").ifBlank { WearDayKey.today() },
                recordedAtMillis = obj.optLong("recordedAtMillis", System.currentTimeMillis()),
                id = id
            )
        } catch (e: Exception) {
            Log.w(TAG, "Ignoring malformed hydration sync payload", e)
        }
    }
}
