package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UnitSystem
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncStatus
import com.example.data.repository.ActivityRepository
import com.example.data.repository.DeviceInfoRepository
import com.example.data.repository.FoodRepository
import com.example.data.repository.HeartRateRepository
import com.example.data.repository.SleepRepository
import com.example.data.repository.SyncQueueRepository
import com.example.data.repository.UserSettingsRepository
import com.example.data.repository.WaterRepository
import com.example.data.sync.SyncBackoffPolicy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineSyncUnitTest {

    private lateinit var db: LifeSyncDatabase
    private lateinit var syncQueueRepo: SyncQueueRepository
    private lateinit var foodRepo: FoodRepository
    private lateinit var waterRepo: WaterRepository
    private lateinit var sleepRepo: SleepRepository
    private lateinit var heartRateRepo: HeartRateRepository
    private lateinit var activityRepo: ActivityRepository
    private lateinit var settingsRepo: UserSettingsRepository
    private lateinit var deviceInfoRepo: DeviceInfoRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LifeSyncDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        syncQueueRepo = SyncQueueRepository(db)
        foodRepo = FoodRepository(db, syncQueueRepo)
        waterRepo = WaterRepository(db, syncQueueRepo)
        sleepRepo = SleepRepository(db, syncQueueRepo)
        heartRateRepo = HeartRateRepository(db, syncQueueRepo)
        activityRepo = ActivityRepository(db, syncQueueRepo)
        settingsRepo = UserSettingsRepository(db, syncQueueRepo)
        deviceInfoRepo = DeviceInfoRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `exponential backoff scales and caps cleanly`() {
        assertEquals(30_000L, SyncBackoffPolicy.computeNextRetryDelayMs(1))
        assertEquals(60_000L, SyncBackoffPolicy.computeNextRetryDelayMs(2))
        assertEquals(120_000L, SyncBackoffPolicy.computeNextRetryDelayMs(3))
        assertEquals(240_000L, SyncBackoffPolicy.computeNextRetryDelayMs(4))
        assertEquals(SyncBackoffPolicy.MAX_DELAY_MS, SyncBackoffPolicy.computeNextRetryDelayMs(10))
        assertTrue(SyncBackoffPolicy.canRetry(0))
        assertTrue(SyncBackoffPolicy.canRetry(4))
        assertFalse(SyncBackoffPolicy.canRetry(5))
    }

    @Test
    fun `offline food water activity sleep heart rate settings and device info persist locally and queue sync`() =
        runBlocking {
            val uid = "user_offline_test"
            val originalTs = 1_700_000_000_000L

            val food = foodRepo.saveFoodLocally(
                userId = uid,
                title = "Grilled Fish & Rice",
                mealType = "LUNCH",
                calories = 520.0,
                proteinGrams = 38.0,
                carbsGrams = 54.0,
                fatGrams = 14.0,
                note = "Offline meal",
                recordedAtMillis = originalTs
            )
            val water = waterRepo.saveWaterLocally(
                userId = uid,
                title = "Morning Water",
                amountMl = 500.0,
                note = null,
                recordedAtMillis = originalTs + 1000L
            )
            val sleep = sleepRepo.saveSleepLocally(
                userId = uid,
                durationHours = 7.5,
                recordedAtMillis = originalTs + 2000L
            )
            val hr = heartRateRepo.saveHeartRateLocally(
                userId = uid,
                bpm = 68.0,
                recordedAtMillis = originalTs + 3000L
            )
            val activity = activityRepo.saveActivityLocally(
                userId = uid,
                title = "Evening Walk",
                activityType = "WALKING",
                durationMinutes = 35,
                steps = 4200,
                distanceKm = 3.1,
                recordedAtMillis = originalTs + 4000L
            )
            settingsRepo.saveSettingsLocally(
                userId = uid,
                displayName = "Test User",
                preferredLanguage = AppLanguage.BENGALI,
                themeMode = ThemeMode.DARK,
                unitSystem = UnitSystem.METRIC,
                enqueueSync = true
            )
            val device = deviceInfoRepo.captureCurrentDevice(uid)

            assertEquals(SyncStatus.PENDING, food.syncStatus)
            assertEquals(originalTs, food.recordedAtMillis)
            assertEquals(1, foodRepo.observeFoodEntries(uid).first().size)
            assertEquals(1, waterRepo.observeWaterEntries(uid).first().size)
            assertEquals(1, sleepRepo.observeSleepSessions(uid).first().size)
            assertEquals(1, heartRateRepo.observeHeartRateRecords(uid).first().size)
            assertEquals(1, activityRepo.observeActivitySessions(uid).first().size)
            assertNotNull(settingsRepo.observeSettings(uid).first())
            assertEquals("PHONE", device.deviceType)
            assertEquals(1, deviceInfoRepo.observeDevices(uid).first().size)

            val queue = syncQueueRepo.getAllForUser(uid)
            assertEquals(6, queue.size)
            assertEquals(water.id, queue.first { it.entityType == SyncEntityType.WATER }.entityId)
            assertEquals(sleep.id, queue.first { it.entityType == SyncEntityType.SLEEP }.entityId)
            assertEquals(hr.id, queue.first { it.entityType == SyncEntityType.HEART_RATE }.entityId)
            assertEquals(activity.id, queue.first { it.entityType == SyncEntityType.ACTIVITY }.entityId)
            assertEquals(originalTs, queue.first { it.entityType == SyncEntityType.FOOD }.originalTimestampMillis)
        }

    @Test
    fun `uuid prevents duplicate sync queue jobs and preserves original timestamp`() = runBlocking {
        val uid = "user_uuid_test"
        val uuid = UUID.randomUUID().toString()
        val firstTimestamp = 1_700_000_100_000L

        val first = foodRepo.saveFoodLocally(
            id = uuid,
            userId = uid,
            title = "Oats",
            mealType = "BREAKFAST",
            calories = 300.0,
            proteinGrams = 10.0,
            carbsGrams = 50.0,
            fatGrams = 6.0,
            note = null,
            recordedAtMillis = firstTimestamp
        )
        // Re-save same UUID (e.g., edit or duplicate trigger)
        foodRepo.saveFoodLocally(
            id = uuid,
            userId = uid,
            title = "Oats with Banana",
            mealType = "BREAKFAST",
            calories = 390.0,
            proteinGrams = 12.0,
            carbsGrams = 70.0,
            fatGrams = 6.0,
            note = "Updated offline",
            recordedAtMillis = firstTimestamp + 60_000L
        )

        val entries = foodRepo.observeFoodEntries(uid).first()
        val queue = syncQueueRepo.getAllForUser(uid)

        assertEquals(1, entries.size)
        assertEquals(1, queue.size)
        assertEquals(first.id, queue.first().entityId)
        assertEquals(firstTimestamp, queue.first().originalTimestampMillis)
        assertTrue(queue.first().payloadJson.contains("Oats with Banana"))
    }

    @Test
    fun `failed sync applies retry backoff and never deletes unsynchronized local record`() = runBlocking {
        val uid = "user_retry_test"
        val entry = foodRepo.saveFoodLocally(
            userId = uid,
            title = "Dal & Roti",
            mealType = "DINNER",
            calories = 410.0,
            proteinGrams = 16.0,
            carbsGrams = 68.0,
            fatGrams = 8.0,
            note = null
        )

        val job = syncQueueRepo.getAllForUser(uid).single()
        val failAt = 1_700_000_500_000L
        syncQueueRepo.markFailed(job, "Network unavailable", nowMillis = failAt)

        // Immediately after failure, job should wait for backoff window
        assertEquals(0, syncQueueRepo.getEligibleJobs(uid, nowMillis = failAt + 1_000L).size)
        assertEquals(1, syncQueueRepo.observeFailedCount(uid).first())

        // After backoff expires, job is eligible again
        val afterBackoff = failAt + SyncBackoffPolicy.BASE_DELAY_MS + 100L
        assertEquals(1, syncQueueRepo.getEligibleJobs(uid, nowMillis = afterBackoff).size)

        // Manual retry resets failed jobs immediately
        syncQueueRepo.resetFailedForUser(uid)
        assertEquals(0, syncQueueRepo.observeFailedCount(uid).first())
        assertEquals(1, syncQueueRepo.getEligibleJobs(uid, nowMillis = failAt).size)

        // Deleting locally creates a tombstone without physically deleting the unsynced record
        foodRepo.markDeletedLocally(uid, entry.id)
        val rawRow = db.foodEntryDao().getById(entry.id)
        assertNotNull(rawRow)
        assertTrue(rawRow!!.deletedLocally)
        // Active UI list hides the tombstoned record while DB preserves it safely
        assertEquals(0, foodRepo.observeFoodEntries(uid).first().size)
    }
}
