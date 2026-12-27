package com.example.data.wearsync

import android.content.Context
import com.example.core.preferences.UserPreferences
import com.example.data.local.LifeSyncDatabase
import com.example.data.repository.LOCAL_GUEST_UID
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Orchestrates two-way Android <-> Wear OS <-> Firebase synchronization:
 * - Holds the five sync components cleanly.
 * - Watches internet restoration (offline -> online) to upload authorized pending records to Firebase.
 * - Flushes pending Phone -> Watch settings when the watch reconnects or user taps Sync.
 */
class WearSyncCoordinator(
    private val context: Context,
    val localDb: LifeSyncDatabase,
    private val networkMonitor: NetworkMonitor,
    private val syncScheduler: SyncScheduler,
    val transport: WearTransport = PlayServicesWearTransport(context),
    val bluetoothProvider: BluetoothStatusProvider = AndroidBluetoothStatusProvider(context),
    private val activeUserProvider: () -> Pair<String, Boolean> = {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user != null) user.uid to true else LOCAL_GUEST_UID to false
    },
    private val cloudUploadTrigger: (userId: String) -> Unit = { uid ->
        syncScheduler.enqueueImmediateSync(uid)
    }
) {
    val connectionManager = DeviceConnectionManager(bluetoothProvider, transport)
    val queueManager = SyncQueueManager(context, localDb)
    val statusManager = SyncStatusManager()

    val phoneToWatchRepository = PhoneToWatchRepository(
        connectionManager = connectionManager,
        queueManager = queueManager,
        statusManager = statusManager,
        transport = transport
    )

    val watchToPhoneRepository = WatchToPhoneRepository(
        localDb = localDb,
        queueManager = queueManager,
        statusManager = statusManager,
        transport = transport,
        activeUserProvider = activeUserProvider,
        isInternetAvailable = { networkMonitor.checkCurrentConnectivity() },
        triggerCloudUpload = cloudUploadTrigger
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastObservedOnline: Boolean? = null
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            connectionManager.refreshConnection().let { statusManager.updateConnection(it) }
            statusManager.updateCounts(
                pendingToWatch = queueManager.pendingWatchOutboundCount.value,
                receivedFromWatch = queueManager.receivedWatchCount.value,
                duplicatesBlocked = queueManager.duplicateBlockedCount.value
            )
            phoneToWatchRepository.flushPendingToWatch()
        }
        scope.launch {
            networkMonitor.isOnline
                .collect { online ->
                    onConnectivityChanged(online)
                }
        }
        scope.launch {
            queueManager.pendingWatchOutboundCount.collect { count ->
                statusManager.updateCounts(pendingToWatch = count)
            }
        }
    }

    /**
     * Exposed internally for deterministic testing of no-internet -> internet-restored transitions.
     */
    fun onConnectivityChanged(isOnline: Boolean) {
        val wasOnline = lastObservedOnline
        lastObservedOnline = isOnline
        statusManager.updateInternet(isOnline)

        if (isOnline && wasOnline == false) {
            val (uid, isAuthorized) = activeUserProvider()
            if (isAuthorized) {
                cloudUploadTrigger(uid)
                statusManager.setMessage("Internet restored; uploading pending records")
            } else {
                statusManager.setMessage("Internet restored; sign in to back up records")
            }
        } else if (!isOnline) {
            statusManager.setMessage("Offline; records saved locally")
        }
    }

    fun pushSettingsAsync(preferences: UserPreferences) {
        scope.launch {
            phoneToWatchRepository.enqueueAndSendSettings(preferences)
        }
    }

    fun syncNowAsync() {
        scope.launch {
            statusManager.updateSyncing(true, "Checking watch and cloud queues…")
            val conn = connectionManager.refreshConnection()
            statusManager.updateConnection(conn)
            phoneToWatchRepository.flushPendingToWatch()

            val (uid, isAuthorized) = activeUserProvider()
            val online = networkMonitor.checkCurrentConnectivity()
            statusManager.updateInternet(online)
            if (isAuthorized && online) {
                cloudUploadTrigger(uid)
            }
            statusManager.updateSyncing(false)
        }
    }

    companion object {
        @Volatile
        private var instance: WearSyncCoordinator? = null

        fun getOrCreate(
            context: Context,
            localDb: LifeSyncDatabase,
            networkMonitor: NetworkMonitor,
            syncScheduler: SyncScheduler
        ): WearSyncCoordinator {
            return instance ?: synchronized(this) {
                instance ?: WearSyncCoordinator(
                    context = context.applicationContext,
                    localDb = localDb,
                    networkMonitor = networkMonitor,
                    syncScheduler = syncScheduler
                ).also { instance = it }
            }
        }
    }
}
