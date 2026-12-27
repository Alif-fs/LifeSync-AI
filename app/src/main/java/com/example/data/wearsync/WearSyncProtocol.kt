package com.example.data.wearsync

import org.json.JSONObject

object WearSyncProtocol {
    const val CAPABILITY_PHONE_APP = "lifesync_phone_app"
    const val CAPABILITY_WEAR_APP = "lifesync_wear_app"

    const val PATH_SYNC_BATCH = "/lifesync/sync/batch"
    const val PATH_SYNC_ACK = "/lifesync/sync/ack"
    const val PATH_SETTINGS_SYNC = "/lifesync/settings"
    const val PATH_SETTINGS_ACK = "/lifesync/settings/ack"
    const val PATH_SLEEP_SUMMARY = "/lifesync/sleep_summary"
    const val PATH_HYDRATION_SYNC = "/lifesync/hydration_sync"
    const val PATH_PING = "/lifesync/ping"

    const val KEY_QUEUE_ID = "queue_id"
    const val KEY_ENTITY_TYPE = "entity_type"
    const val KEY_ENTITY_ID = "entity_id"
    const val KEY_OPERATION = "operation"
    const val KEY_PAYLOAD_JSON = "payload_json"
    const val KEY_ORIGINAL_TIMESTAMP = "original_timestamp"
    const val KEY_RECORD_ID = "record_id"
    const val KEY_STATUS = "status"

    const val ENTITY_HEART_RATE = "HEART_RATE"
    const val ENTITY_STEPS = "STEPS"
    const val ENTITY_EXERCISE = "EXERCISE"
    const val ENTITY_HYDRATION = "HYDRATION"
    const val ENTITY_SLEEP = "SLEEP"

    const val OP_UPSERT = "UPSERT"
    const val OP_DELETE = "DELETE"
}

enum class DeviceLinkStatus {
    CHECKING,
    CONNECTED,
    DISCONNECTED,
    BLUETOOTH_UNAVAILABLE,
    DATA_LAYER_UNAVAILABLE
}

data class DeviceConnectionState(
    val status: DeviceLinkStatus = DeviceLinkStatus.DISCONNECTED,
    val connectedNodeId: String? = null,
    val connectedNodeName: String? = null,
    val isNearby: Boolean = false,
    val bluetoothEnabled: Boolean = true,
    val statusMessage: String? = null,
    val checkedAtMillis: Long = 0L
)

data class WatchHealthEnvelope(
    val queueId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val originalTimestampMillis: Long
) {
    companion object {
        fun fromJson(rawJson: String): WatchHealthEnvelope? {
            return try {
                val obj = JSONObject(rawJson)
                val entityType = obj.optString(WearSyncProtocol.KEY_ENTITY_TYPE).trim()
                val entityId = obj.optString(WearSyncProtocol.KEY_ENTITY_ID).trim()
                if (entityType.isEmpty() || entityId.isEmpty()) return null
                WatchHealthEnvelope(
                    queueId = obj.optString(WearSyncProtocol.KEY_QUEUE_ID).ifBlank { entityId },
                    entityType = entityType.uppercase(),
                    entityId = entityId,
                    operation = obj.optString(WearSyncProtocol.KEY_OPERATION, WearSyncProtocol.OP_UPSERT).uppercase(),
                    payloadJson = obj.optString(WearSyncProtocol.KEY_PAYLOAD_JSON, "{}"),
                    originalTimestampMillis = obj.optLong(
                        WearSyncProtocol.KEY_ORIGINAL_TIMESTAMP,
                        System.currentTimeMillis()
                    )
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class PhoneSettingsPayload(
    val recordId: String,
    val themeMode: String,
    val preferredLanguage: String,
    val unitSystem: String,
    val dailyStepGoal: Long = 8000L,
    val dailyWaterGoalMl: Int = 2500,
    val updatedAtMillis: Long
) {
    fun toJson(): String = JSONObject().apply {
        put(WearSyncProtocol.KEY_RECORD_ID, recordId)
        put("themeMode", themeMode)
        put("preferredLanguage", preferredLanguage)
        put("unitSystem", unitSystem)
        put("dailyStepGoal", dailyStepGoal)
        put("dailyWaterGoalMl", dailyWaterGoalMl)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()
}

data class SyncAckPayload(
    val queueId: String,
    val entityType: String,
    val entityId: String,
    val status: String,
    val duplicate: Boolean = false,
    val acknowledgedAtMillis: Long = System.currentTimeMillis()
) {
    fun toJson(): String = JSONObject().apply {
        put(WearSyncProtocol.KEY_QUEUE_ID, queueId)
        put(WearSyncProtocol.KEY_ENTITY_TYPE, entityType)
        put(WearSyncProtocol.KEY_ENTITY_ID, entityId)
        put(WearSyncProtocol.KEY_STATUS, status)
        put("duplicate", duplicate)
        put("acknowledgedAtMillis", acknowledgedAtMillis)
    }.toString()
}

data class OutboundWatchItem(
    val recordId: String,
    val path: String,
    val payloadJson: String,
    val originalTimestampMillis: Long,
    val retryCount: Int = 0,
    val nextRetryAtMillis: Long = 0L,
    val lastError: String? = null
)

sealed interface WatchIngestResult {
    data class Stored(val entityId: String, val queuedForCloud: Boolean) : WatchIngestResult
    data class Duplicate(val entityId: String) : WatchIngestResult
    data class Rejected(val reason: String) : WatchIngestResult
}
