package com.example.data.wearsync

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks real paired Wear OS watch connectivity, Bluetooth state, and Data Layer availability.
 * Never reports CONNECTED unless Bluetooth is available and a reachable watch node is returned.
 */
class DeviceConnectionManager(
    private val bluetoothProvider: BluetoothStatusProvider,
    private val transport: WearTransport
) {
    constructor(context: Context) : this(
        bluetoothProvider = AndroidBluetoothStatusProvider(context),
        transport = PlayServicesWearTransport(context)
    )

    private val _state = MutableStateFlow(DeviceConnectionState())
    val state: StateFlow<DeviceConnectionState> = _state.asStateFlow()

    suspend fun refreshConnection(): DeviceConnectionState {
        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(status = DeviceLinkStatus.CHECKING, checkedAtMillis = now)

        val btState = bluetoothProvider.checkBluetooth()
        if (btState != BluetoothCheckResult.ENABLED) {
            val message = if (btState == BluetoothCheckResult.DISABLED) {
                "Bluetooth is turned off"
            } else {
                "Bluetooth is unavailable on this device"
            }
            val unavailable = DeviceConnectionState(
                status = DeviceLinkStatus.BLUETOOTH_UNAVAILABLE,
                bluetoothEnabled = false,
                statusMessage = message,
                checkedAtMillis = now
            )
            _state.value = unavailable
            return unavailable
        }

        if (!transport.isDataLayerAvailable()) {
            val missing = DeviceConnectionState(
                status = DeviceLinkStatus.DATA_LAYER_UNAVAILABLE,
                bluetoothEnabled = true,
                statusMessage = "Wearable Data Layer services unavailable",
                checkedAtMillis = now
            )
            _state.value = missing
            return missing
        }

        val nodes = transport.findReachableWatchNodes(WearSyncProtocol.CAPABILITY_WEAR_APP)
        val target = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull()
        val resolved = if (target != null) {
            DeviceConnectionState(
                status = DeviceLinkStatus.CONNECTED,
                connectedNodeId = target.id,
                connectedNodeName = target.displayName.ifBlank { "Wear OS Watch" },
                isNearby = target.isNearby,
                bluetoothEnabled = true,
                statusMessage = null,
                checkedAtMillis = now
            )
        } else {
            DeviceConnectionState(
                status = DeviceLinkStatus.DISCONNECTED,
                bluetoothEnabled = true,
                statusMessage = "No paired watch reachable",
                checkedAtMillis = now
            )
        }
        _state.value = resolved
        return resolved
    }
}
