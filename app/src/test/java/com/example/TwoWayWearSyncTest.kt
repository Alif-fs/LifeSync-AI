package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.core.preferences.UserPreferences
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.SyncStatus
import com.example.data.remote.DataSource
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncScheduler
import com.example.data.wearsync.BluetoothCheckResult
import com.example.data.wearsync.BluetoothStatusProvider
import com.example.data.wearsync.ConnectedWearNode
import com.example.data.wearsync.DeviceConnectionManager
import com.example.data.wearsync.DeviceLinkStatus
import com.example.data.wearsync.PhoneToWatchRepository
import com.example.data.wearsync.SyncQueueManager
import com.example.data.wearsync.SyncStatusManager
import com.example.data.wearsync.WatchHealthEnvelope
import com.example.data.wearsync.WatchIngestResult
import com.example.data.wearsync.WatchToPhoneRepository
import com.example.data.wearsync.WearSyncCoordinator
import com.example.data.wearsync.WearSyncProtocol
import com.example.data.wearsync.WearTransport
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeBluetoothProvider(var result: BluetoothCheckResult) : BluetoothStatusProvider {
    override fun checkBluetooth(): BluetoothCheckResult = result
}

private class FakeWearTransport : WearTransport {
    var dataLayerAvailable = true
    var reachableNodes: List<ConnectedWearNode> = emptyList()
    var failSends = false
    val sentMessages = mutableListOf<Triple<String, String, String>>()
    val putDataItems = mutableListOf<Pair<String, String>>()

    override fun isDataLayerAvailable(): Boolean = dataLayerAvailable

    override suspend fun findReachableWatchNodes(capability: String): List<ConnectedWearNode> = reachableNodes

    override suspend fun sendMessage(nodeId: String, path: String, payloadBytes: ByteArray): Result<Unit> {
        return if (failSends) {
            Result.failure(RuntimeException("Simulated transport failure"))
        } else {
            sentMessages.add(Triple(nodeId, path, payloadBytes.toString(Charsets.UTF_8)))
            Result.success(Unit)
        }
    }

    override suspend fun putDataItem(
        path: String,
        recordId: String,
        payloadJson: String,
        timestampMillis: Long
    ): Result<Unit> {
        return if (failSends) {
            Result.failure(RuntimeException("Simulated DataClient failure"))
        } else {
            putDataItems.add(path to recordId)
            Result.success(Unit)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwoWayWearSyncTest {

    private lateinit var context: Context
    private lateinit var db: LifeSyncDatabase
    private lateinit var fakeBt: FakeBluetoothProvider
    private lateinit var fakeTransport: FakeWearTransport
    private lateinit var connectionManager: DeviceConnectionManager
    private lateinit var queueManager: SyncQueueManager
    private lateinit var statusManager: SyncStatusManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // Clear persistent queue prefs before each test for isolation
        context.getSharedPreferences("lifesync_two_way_wear_sync_queue", Context.MODE_PRIVATE)
            .edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, LifeSyncDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
        fakeBt = FakeBluetoothProvider(BluetoothCheckResult.ENABLED)
        fakeTransport = FakeWearTransport()
        connectionManager = DeviceConnectionManager(fakeBt, fakeTransport)
        queueManager = SyncQueueManager(context, db)
        statusManager = SyncStatusManager()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `connected watch syncs health records with WEAR_OS source, preserves timestamp, uploads and sends ACK`() = runBlocking {
        fakeTransport.reachableNodes = listOf(ConnectedWearNode("watch-1", "Pixel Watch", true))
        val triggeredUploads = mutableListOf<String>()

        val watchToPhone = WatchToPhoneRepository(
            localDb = db,
            queueManager = queueManager,
            statusManager = statusManager,
            transport = fakeTransport,
            activeUserProvider = { "uid-cloud" to true },
            isInternetAvailable = { true },
            triggerCloudUpload = { triggeredUploads.add(it) }
        )

        val originalTs = 1_700_000_123_000L
        val envelope = WatchHealthEnvelope(
            queueId = "q-hr-1",
            entityType = WearSyncProtocol.ENTITY_HEART_RATE,
            entityId = "hr-uuid-1",
            operation = WearSyncProtocol.OP_UPSERT,
            payloadJson = JSONObject().put("bpm", 74).put("accuracy", "HIGH").toString(),
            originalTimestampMillis = originalTs
        )

        val ingest = watchToPhone.handleIncomingEnvelope(envelope, "watch-1")
        assertTrue(ingest is WatchIngestResult.Stored)
        assertTrue((ingest as WatchIngestResult.Stored).queuedForCloud)
        assertEquals(listOf("uid-cloud"), triggeredUploads)

        val stored = db.heartRateRecordDao().getById("hr-uuid-1")
        assertEquals(74.0, stored?.bpm ?: 0.0, 0.01)
        assertEquals(DataSource.WEAR_OS.name, stored?.source)
        assertEquals(originalTs, stored?.recordedAtMillis)
        assertEquals(SyncStatus.PENDING, stored?.syncStatus)

        val ackMsg = fakeTransport.sentMessages.single { it.second == WearSyncProtocol.PATH_SYNC_ACK }
        assertEquals("watch-1", ackMsg.first)
        assertTrue(ackMsg.third.contains("hr-uuid-1"))
        assertTrue(ackMsg.third.contains("q-hr-1"))

        // Phone -> Watch settings delivery + ACK clearance
        val phoneToWatch = PhoneToWatchRepository(connectionManager, queueManager, statusManager, fakeTransport)
        val delivery = phoneToWatch.enqueueAndSendSettings(
            preferences = UserPreferences(
                themeMode = ThemeMode.LIGHT,
                language = AppLanguage.BENGALI,
                unitSystem = UnitSystem.METRIC
            ),
            recordId = "set-1"
        )
        assertEquals(1, delivery.sent)
        assertEquals(1, queueManager.pendingWatchOutboundCount.value)

        val cleared = phoneToWatch.handleSettingsAck(
            JSONObject().put(WearSyncProtocol.KEY_RECORD_ID, "set-1").toString()
        )
        assertTrue(cleared)
        assertEquals(0, queueManager.pendingWatchOutboundCount.value)
    }

    @Test
    fun `disconnected watch queues phone settings locally and flushes on reconnect`() = runBlocking {
        fakeTransport.reachableNodes = emptyList()
        val phoneToWatch = PhoneToWatchRepository(connectionManager, queueManager, statusManager, fakeTransport)

        val offlineResult = phoneToWatch.enqueueAndSendSettings(
            preferences = UserPreferences(themeMode = ThemeMode.DARK),
            recordId = "set-offline"
        )
        assertEquals(DeviceLinkStatus.DISCONNECTED, offlineResult.linkStatus)
        assertEquals(0, offlineResult.sent)
        assertEquals(1, queueManager.pendingWatchOutboundCount.value)
        assertTrue(fakeTransport.sentMessages.isEmpty())

        // Reconnect watch and flush
        fakeTransport.reachableNodes = listOf(ConnectedWearNode("watch-2", "Galaxy Watch", true))
        val reconnectResult = phoneToWatch.flushPendingToWatch()
        assertEquals(DeviceLinkStatus.CONNECTED, reconnectResult.linkStatus)
        assertEquals(1, reconnectResult.sent)
        assertEquals(1, fakeTransport.sentMessages.count { it.second == WearSyncProtocol.PATH_SETTINGS_SYNC })
    }

    @Test
    fun `bluetooth unavailable reports honest status and preserves outbound queue`() = runBlocking {
        fakeBt.result = BluetoothCheckResult.DISABLED
        fakeTransport.reachableNodes = listOf(ConnectedWearNode("watch-1", "Pixel Watch", true))

        val phoneToWatch = PhoneToWatchRepository(connectionManager, queueManager, statusManager, fakeTransport)
        val result = phoneToWatch.enqueueAndSendSettings(
            preferences = UserPreferences(themeMode = ThemeMode.LIGHT),
            recordId = "set-bt-off"
        )

        assertEquals(DeviceLinkStatus.BLUETOOTH_UNAVAILABLE, result.linkStatus)
        assertEquals(0, result.sent)
        assertEquals(1, queueManager.pendingWatchOutboundCount.value)
        assertTrue(fakeTransport.sentMessages.isEmpty())
    }

    @Test
    fun `no internet stores watch record locally and sends watch ACK without triggering cloud upload`() = runBlocking {
        var cloudUploadCalls = 0
        val watchToPhone = WatchToPhoneRepository(
            localDb = db,
            queueManager = queueManager,
            statusManager = statusManager,
            transport = fakeTransport,
            activeUserProvider = { "uid-cloud" to true },
            isInternetAvailable = { false },
            triggerCloudUpload = { cloudUploadCalls++ }
        )

        val envelope = WatchHealthEnvelope(
            queueId = "q-water-1",
            entityType = WearSyncProtocol.ENTITY_HYDRATION,
            entityId = "water-uuid-1",
            operation = WearSyncProtocol.OP_UPSERT,
            payloadJson = JSONObject().put("amountMl", 250).toString(),
            originalTimestampMillis = 1_700_000_500_000L
        )
        val res = watchToPhone.handleIncomingEnvelope(envelope, "watch-1")
        assertTrue(res is WatchIngestResult.Stored)
        assertFalse((res as WatchIngestResult.Stored).queuedForCloud)
        assertEquals(0, cloudUploadCalls)
        assertEquals(1, db.waterEntryDao().getAllActiveForUser("uid-cloud").size)
        assertEquals(1, db.syncQueueDao().getAllForUser("uid-cloud").size)
        assertEquals(1, fakeTransport.sentMessages.count { it.second == WearSyncProtocol.PATH_SYNC_ACK })
    }

    @Test
    fun `internet restored triggers authorized Firebase upload and skips unauthorized guest`() = runBlocking {
        val uploadedFor = mutableListOf<String>()
        val authCoordinator = WearSyncCoordinator(
            context = context,
            localDb = db,
            networkMonitor = NetworkMonitor(context),
            syncScheduler = SyncScheduler(context),
            transport = fakeTransport,
            bluetoothProvider = fakeBt,
            activeUserProvider = { "uid-cloud" to true },
            cloudUploadTrigger = { uploadedFor.add(it) }
        )

        authCoordinator.onConnectivityChanged(false)
        assertFalse(authCoordinator.statusManager.status.value.isInternetAvailable)
        authCoordinator.onConnectivityChanged(true)
        assertTrue(authCoordinator.statusManager.status.value.isInternetAvailable)
        assertEquals(listOf("uid-cloud"), uploadedFor)

        val guestUploads = mutableListOf<String>()
        val guestCoordinator = WearSyncCoordinator(
            context = context,
            localDb = db,
            networkMonitor = NetworkMonitor(context),
            syncScheduler = SyncScheduler(context),
            transport = fakeTransport,
            bluetoothProvider = fakeBt,
            activeUserProvider = { "local_guest" to false },
            cloudUploadTrigger = { guestUploads.add(it) }
        )
        guestCoordinator.onConnectivityChanged(false)
        guestCoordinator.onConnectivityChanged(true)
        assertTrue(guestUploads.isEmpty())
    }

    @Test
    fun `duplicate messages block duplicate inserts and still ACK the watch`() = runBlocking {
        val uploads = mutableListOf<String>()
        val watchToPhone = WatchToPhoneRepository(
            localDb = db,
            queueManager = queueManager,
            statusManager = statusManager,
            transport = fakeTransport,
            activeUserProvider = { "uid-cloud" to true },
            isInternetAvailable = { true },
            triggerCloudUpload = { uploads.add(it) }
        )

        val originalTs = 1_700_000_999_000L
        val envelope = WatchHealthEnvelope(
            queueId = "q-ex-1",
            entityType = WearSyncProtocol.ENTITY_EXERCISE,
            entityId = "ex-uuid-1",
            operation = WearSyncProtocol.OP_UPSERT,
            payloadJson = JSONObject()
                .put("exerciseTypeName", "Walking")
                .put("durationSeconds", 1800)
                .put("activeCalories", 145.0)
                .put("distanceMeters", 2400.0)
                .toString(),
            originalTimestampMillis = originalTs
        )

        val first = watchToPhone.handleIncomingEnvelope(envelope, "watch-1")
        val second = watchToPhone.handleIncomingEnvelope(envelope, "watch-1")

        assertTrue(first is WatchIngestResult.Stored)
        assertTrue(second is WatchIngestResult.Duplicate)
        assertEquals(1, db.activitySessionDao().getAllActiveForUser("uid-cloud").size)
        assertEquals(1, db.syncQueueDao().getAllForUser("uid-cloud").size)
        assertEquals(originalTs, db.activitySessionDao().getById("ex-uuid-1")?.recordedAtMillis)
        assertEquals(1, uploads.size)
        assertEquals(1, statusManager.status.value.duplicatesBlockedCount)
        assertEquals(2, fakeTransport.sentMessages.count { it.second == WearSyncProtocol.PATH_SYNC_ACK })
        assertTrue(fakeTransport.sentMessages[1].third.contains("DUPLICATE_ACKED"))
    }
}
