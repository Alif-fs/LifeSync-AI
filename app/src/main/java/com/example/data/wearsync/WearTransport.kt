package com.example.data.wearsync

import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class ConnectedWearNode(
    val id: String,
    val displayName: String,
    val isNearby: Boolean
)

enum class BluetoothCheckResult {
    ENABLED,
    DISABLED,
    UNAVAILABLE
}

interface BluetoothStatusProvider {
    fun checkBluetooth(): BluetoothCheckResult
}

interface WearTransport {
    fun isDataLayerAvailable(): Boolean
    suspend fun findReachableWatchNodes(capability: String): List<ConnectedWearNode>
    suspend fun sendMessage(nodeId: String, path: String, payloadBytes: ByteArray): Result<Unit>
    suspend fun putDataItem(path: String, recordId: String, payloadJson: String, timestampMillis: Long): Result<Unit>
}

class AndroidBluetoothStatusProvider(context: Context) : BluetoothStatusProvider {
    private val appContext = context.applicationContext

    override fun checkBluetooth(): BluetoothCheckResult {
        return try {
            val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                ?: return BluetoothCheckResult.UNAVAILABLE
            val adapter = manager.adapter ?: return BluetoothCheckResult.UNAVAILABLE
            if (adapter.isEnabled) BluetoothCheckResult.ENABLED else BluetoothCheckResult.DISABLED
        } catch (_: SecurityException) {
            // Avoid requesting unnecessary runtime Bluetooth permissions; fall back to Data Layer node discovery.
            BluetoothCheckResult.ENABLED
        } catch (_: Exception) {
            BluetoothCheckResult.UNAVAILABLE
        }
    }
}

class PlayServicesWearTransport(context: Context) : WearTransport {
    private val appContext = context.applicationContext
    private val capabilityClient by lazy { Wearable.getCapabilityClient(appContext) }
    private val nodeClient by lazy { Wearable.getNodeClient(appContext) }
    private val messageClient by lazy { Wearable.getMessageClient(appContext) }
    private val dataClient by lazy { Wearable.getDataClient(appContext) }

    override fun isDataLayerAvailable(): Boolean {
        return try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(appContext) == ConnectionResult.SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun findReachableWatchNodes(capability: String): List<ConnectedWearNode> {
        return try {
            val capInfo = runCatching {
                capabilityClient.getCapability(capability, CapabilityClient.FILTER_REACHABLE).await()
            }.getOrNull()

            val fromCap = capInfo?.nodes?.map {
                ConnectedWearNode(id = it.id, displayName = it.displayName, isNearby = it.isNearby)
            }.orEmpty()

            if (fromCap.isNotEmpty()) {
                fromCap.sortedByDescending { it.isNearby }
            } else {
                nodeClient.connectedNodes.await().map {
                    ConnectedWearNode(id = it.id, displayName = it.displayName, isNearby = it.isNearby)
                }.sortedByDescending { it.isNearby }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query reachable watch nodes", e)
            emptyList()
        }
    }

    override suspend fun sendMessage(nodeId: String, path: String, payloadBytes: ByteArray): Result<Unit> {
        return try {
            messageClient.sendMessage(nodeId, path, payloadBytes).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "MessageClient sendMessage failed for $path", e)
            Result.failure(e)
        }
    }

    override suspend fun putDataItem(
        path: String,
        recordId: String,
        payloadJson: String,
        timestampMillis: Long
    ): Result<Unit> {
        return try {
            val request = PutDataMapRequest.create(path).apply {
                dataMap.putString(WearSyncProtocol.KEY_RECORD_ID, recordId)
                dataMap.putString(WearSyncProtocol.KEY_PAYLOAD_JSON, payloadJson)
                dataMap.putLong(WearSyncProtocol.KEY_ORIGINAL_TIMESTAMP, timestampMillis)
            }.asPutDataRequest().setUrgent()
            dataClient.putDataItem(request).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "DataClient putDataItem failed for $path", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "PlayServicesWearTx"
    }
}
