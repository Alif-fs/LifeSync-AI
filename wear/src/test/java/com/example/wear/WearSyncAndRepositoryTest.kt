package com.example.wear

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.wear.data.local.WearDatabase
import com.example.wear.data.local.WearHealthLocalRepository
import com.example.wear.data.local.WearPreferencesRepository
import com.example.wear.data.local.WearSleepSummaryEntity
import com.example.wear.data.local.WearSyncBackoffPolicy
import com.example.wear.data.local.WearSyncEntityType
import com.example.wear.data.local.WearSyncQueueRepository
import com.example.wear.data.local.WearSyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WearSyncAndRepositoryTest {

    private lateinit var db: WearDatabase
    private lateinit var syncQueue: WearSyncQueueRepository
    private lateinit var healthRepo: WearHealthLocalRepository
    private lateinit var prefsRepo: WearPreferencesRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WearDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
        syncQueue = WearSyncQueueRepository(db)
        healthRepo = WearHealthLocalRepository(db, syncQueue)
        prefsRepo = WearPreferencesRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `empty watch database reports no fabricated heart rate steps or sleep`() = runBlocking {
        assertNull(healthRepo.observeLatestHeartRate().first())
        assertNull(healthRepo.observeTodaySteps("2026-12-21").first())
        assertNull(healthRepo.observeLatestSleep().first())
        assertEquals(0, healthRepo.observeTodayHydrationMl("2026-12-21").first())
        assertTrue(syncQueue.getAll().isEmpty())
    }

    @Test
    fun `saving daily steps multiple times deduplicates sync queue by dayKey UUID`() = runBlocking {
        val first = healthRepo.saveDailySteps(
            steps = 1200L,
            windowStartMillis = 1000L,
            windowEndMillis = 2000L,
            source = "Health Services",
            dayKey = "2026-12-21",
            recordedAtMillis = 2000L
        )
        val second = healthRepo.saveDailySteps(
            steps = 3450L,
            windowStartMillis = 1000L,
            windowEndMillis = 5000L,
            source = "Health Services",
            dayKey = "2026-12-21",
            recordedAtMillis = 5000L
        )

        assertEquals(first.id, second.id)
        val jobs = syncQueue.getAll()
        assertEquals(1, jobs.size)
        assertEquals(WearSyncEntityType.STEPS, jobs[0].entityType)
        assertEquals(2000L, jobs[0].originalTimestampMillis)
        assertTrue(jobs[0].payloadJson.contains("3450"))
    }

    @Test
    fun `hydration offline logging and undo keep local tombstones and queue DELETE`() = runBlocking {
        val entry = healthRepo.addHydrationEntry(amountMl = 250, dayKey = "2026-12-21", recordedAtMillis = 10_000L)
        assertEquals(250, healthRepo.observeTodayHydrationMl("2026-12-21").first())
        assertEquals(1, syncQueue.getAll().size)

        healthRepo.deleteHydrationEntry(entry.id)
        assertEquals(0, healthRepo.observeTodayHydrationMl("2026-12-21").first())
        val jobs = syncQueue.getAll()
        assertEquals(1, jobs.size)
        assertEquals("DELETE", jobs[0].operation)
    }

    @Test
    fun `heart rate and exercise sessions persist locally with PENDING status`() = runBlocking {
        val hr = healthRepo.saveHeartRate(bpm = 72, accuracy = "HIGH", source = "Health Services (on-demand)")
        val session = healthRepo.saveExerciseSession(
            exerciseTypeName = "Walking",
            startMillis = 1_000L,
            endMillis = 61_000L,
            durationSeconds = 60L,
            activeCalories = 12.5,
            distanceMeters = 90.0,
            avgHeartRateBpm = 94,
            maxHeartRateBpm = 101,
            source = "Health Services (watch)"
        )
        assertEquals(WearSyncStatus.PENDING, hr.syncStatus)
        assertEquals(WearSyncStatus.PENDING, session.syncStatus)
        assertEquals(2, syncQueue.getAll().size)

        val job = syncQueue.getAll().first { it.entityId == hr.id }
        syncQueue.markCompleted(job)
        assertEquals(WearSyncStatus.SYNCED, healthRepo.observeLatestHeartRate().first()?.syncStatus)
        assertEquals(1, syncQueue.getAll().size)
    }

    @Test
    fun `backoff policy increases exponentially and caps at 15 minutes`() {
        val d1 = WearSyncBackoffPolicy.computeDelayMillis(1)
        val d2 = WearSyncBackoffPolicy.computeDelayMillis(2)
        val d3 = WearSyncBackoffPolicy.computeDelayMillis(3)
        val dHigh = WearSyncBackoffPolicy.computeDelayMillis(20)

        assertEquals(15_000L, d1)
        assertEquals(30_000L, d2)
        assertEquals(60_000L, d3)
        assertEquals(15 * 60 * 1000L, dHigh)
    }

    @Test
    fun `theme toggle and sleep summary persist accurately`() = runBlocking {
        prefsRepo.setDarkTheme(false)
        assertEquals(false, prefsRepo.get().darkThemeEnabled)

        healthRepo.upsertSleepSummaryFromSource(
            WearSleepSummaryEntity(
                id = "sleep-1",
                startMillis = 1_000L,
                endMillis = 28_900_000L,
                durationMinutes = 480,
                deepMinutes = null,
                lightMinutes = null,
                remMinutes = null,
                awakeMinutes = null,
                source = "Watch activity state",
                receivedAtMillis = 29_000_000L
            )
        )
        val stored = healthRepo.observeLatestSleep().first()
        assertEquals(480, stored?.durationMinutes)
        assertNull(stored?.deepMinutes)
    }
}
