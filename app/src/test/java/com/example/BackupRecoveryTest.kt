package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.preferences.AppPreferences
import com.example.data.backup.BackupCloudGateway
import com.example.data.backup.BackupEngine
import com.example.data.backup.BackupRecoveryManager
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SyncStatus
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.NutritionLogDto
import com.example.data.remote.UserProfileDto
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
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
import java.io.File
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRecoveryTest {

    private lateinit var context: Context
    private lateinit var db: LifeSyncDatabase
    private lateinit var preferences: AppPreferences
    private lateinit var tempPhotosDir: File
    private lateinit var fakeGateway: FakeBackupCloudGateway
    private var currentAuthUid: String? = "user_alpha"
    private var authDeleteResult: Result<Unit> = Result.success(Unit)

    private lateinit var manager: BackupRecoveryManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LifeSyncDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = AppPreferences(context)
        preferences.clearAccountBackupMetadata("user_alpha")
        preferences.clearAccountBackupMetadata("user_beta")
        preferences.setUploadPrivatePhotosConsent(false)

        tempPhotosDir = File(context.cacheDir, "test_food_scans_${System.nanoTime()}").apply { mkdirs() }
        fakeGateway = FakeBackupCloudGateway()
        currentAuthUid = "user_alpha"
        authDeleteResult = Result.success(Unit)

        manager = BackupRecoveryManager(
            localDb = db,
            cloudGateway = fakeGateway,
            preferences = preferences,
            syncScheduler = null,
            authUidProvider = { currentAuthUid },
            deleteAuthAccount = { authDeleteResult },
            privatePhotosDirProvider = { tempPhotosDir },
            currentDeviceLabelProvider = { "Test Pixel 9" }
        )
    }

    @After
    fun tearDown() {
        tempPhotosDir.deleteRecursively()
        db.close()
    }

    @Test
    fun `backup uploads only authenticated user records and skips private photos`() = runBlocking {
        // Seed one private temporary food photo on device
        File(tempPhotosDir, "meal_private.jpg").writeBytes(byteArrayOf(1, 2, 3, 4))

        db.healthMetricDao().upsertAll(
            listOf(
                healthMetric(id = "h_alpha_1", userId = "user_alpha", value = 7.5, status = SyncStatus.PENDING),
                healthMetric(id = "h_beta_1", userId = "user_beta", value = 6.0, status = SyncStatus.PENDING)
            )
        )
        db.nutritionLogDao().upsertAll(
            listOf(
                nutritionLog(id = "n_alpha_1", userId = "user_alpha", title = "Khichuri", status = SyncStatus.PENDING),
                nutritionLog(id = "n_guest_1", userId = "local_guest", title = "Guest Tea", status = SyncStatus.PENDING)
            )
        )

        val result = manager.runManualBackup(expectedUid = "user_alpha").getOrThrow()

        assertTrue(result.isFullySuccessful)
        assertEquals(2, result.uploadedCount)
        assertEquals(1, result.privatePhotosSkipped)
        assertEquals(setOf("h_alpha_1"), fakeGateway.healthStore.keys)
        assertEquals(setOf("n_alpha_1"), fakeGateway.nutritionStore.keys)
        assertTrue(preferences.getLastBackupTimestamp("user_alpha") > 0L)
        assertEquals("Test Pixel 9", preferences.getLastBackupDeviceLabel("user_alpha"))

        // Verify ownership & photo consent invariants directly
        assertFalse(BackupEngine.shouldUploadPrivatePhotos(userConsented = false, cloudPhotoStorageAvailable = false))
        assertFalse(BackupEngine.shouldUploadPrivatePhotos(userConsented = true, cloudPhotoStorageAvailable = false))
        assertFalse(BackupEngine.shouldUploadPrivatePhotos(userConsented = false, cloudPhotoStorageAvailable = true))
        assertTrue(BackupEngine.shouldUploadPrivatePhotos(userConsented = true, cloudPhotoStorageAvailable = true))
    }

    @Test
    fun `repeated backup prevents duplicate uploads and preserves synced state`() = runBlocking {
        db.activityLogDao().upsert(
            activityLog(id = "a_alpha_1", userId = "user_alpha", title = "Morning Walk", status = SyncStatus.PENDING)
        )

        val first = manager.runManualBackup(expectedUid = "user_alpha").getOrThrow()
        assertEquals(1, first.uploadedCount)
        assertEquals(1, fakeGateway.upsertCallCount)

        val second = manager.runManualBackup(expectedUid = "user_alpha").getOrThrow()
        assertEquals(0, second.uploadedCount)
        assertEquals(1, second.skippedDuplicates)
        assertEquals(1, fakeGateway.upsertCallCount)
    }

    @Test
    fun `failed upload keeps local records intact and retries cleanly on recovery`() = runBlocking {
        db.healthMetricDao().upsert(
            healthMetric(id = "h_retry_1", userId = "user_alpha", value = 68.0, status = SyncStatus.PENDING)
        )
        fakeGateway.failNextUpserts = true

        val failedResult = manager.runManualBackup(expectedUid = "user_alpha").getOrThrow()
        assertFalse(failedResult.isFullySuccessful)
        assertEquals(1, failedResult.failedCount)
        assertEquals(0L, preferences.getLastBackupTimestamp("user_alpha"))

        val localAfterFailure = db.healthMetricDao().getAllForUser("user_alpha")
        assertEquals(1, localAfterFailure.size)
        assertEquals(SyncStatus.FAILED, localAfterFailure.first().syncStatus)
        assertFalse(BackupEngine.canSafelyDeleteLocalAfterBackup(pendingCount = 1, failedCount = 1))

        // Recover connectivity and retry failed upload
        fakeGateway.failNextUpserts = false
        val recovered = manager.runManualBackup(expectedUid = "user_alpha", retryFailedFirst = true).getOrThrow()
        assertTrue(recovered.isFullySuccessful)
        assertEquals(1, recovered.uploadedCount)
        assertEquals(0, recovered.failedCount)
        assertTrue(preferences.getLastBackupTimestamp("user_alpha") > 0L)
        assertEquals(SyncStatus.SYNCED, db.healthMetricDao().getAllForUser("user_alpha").first().syncStatus)
        assertEquals(0, db.syncQueueDao().getAllForUser("user_alpha").size)
        assertTrue(BackupEngine.canSafelyDeleteLocalAfterBackup(pendingCount = 0, failedCount = 0))
    }

    @Test
    fun `restore merges cloud records into empty db and protects unsynced local edits`() = runBlocking {
        val nowTs = Timestamp(Date(1_735_000_000_000L))
        fakeGateway.profile = UserProfileDto(
            userId = "user_alpha",
            displayName = "Rahim",
            preferredLanguage = "bn",
            themeMode = "LIGHT",
            unitSystem = "METRIC",
            updatedAt = nowTs
        )
        fakeGateway.healthStore["h_cloud_1"] = HealthMetricDto(
            id = "h_cloud_1",
            userId = "user_alpha",
            metricType = "SLEEP_HOURS",
            value = 7.8,
            unit = "hrs",
            note = "Cloud sleep",
            source = "MANUAL",
            createdAt = nowTs
        )
        fakeGateway.healthStore["h_other_user"] = HealthMetricDto(
            id = "h_other_user",
            userId = "user_beta",
            metricType = "HEART_RATE",
            value = 92.0,
            unit = "bpm",
            source = "MANUAL",
            createdAt = nowTs
        )
        fakeGateway.nutritionStore["n_conflict"] = NutritionLogDto(
            id = "n_conflict",
            userId = "user_alpha",
            title = "Old Cloud Meal",
            mealType = "LUNCH",
            calories = 300.0,
            createdAt = nowTs
        )
        // Local unsynced edit with the same ID must NOT be overwritten
        db.nutritionLogDao().upsert(
            nutritionLog(id = "n_conflict", userId = "user_alpha", title = "Updated Local Meal", status = SyncStatus.PENDING)
        )

        val restore = manager.restoreFromCloud(expectedUid = "user_alpha").getOrThrow()
        assertEquals(1, restore.restoredHealthCount)
        assertEquals(0, restore.restoredNutritionCount)
        assertEquals(1, restore.preservedLocalUnsynced)
        assertEquals(1, restore.unauthorizedSkipped)
        assertTrue(restore.settingsRestored)

        // Verify local unsynced title preserved and unauthorized user record rejected
        val localNutrition = db.nutritionLogDao().getAllForUser("user_alpha")
        assertEquals("Updated Local Meal", localNutrition.single { it.id == "n_conflict" }.title)
        assertTrue(db.healthMetricDao().getAllForUser("user_alpha").none { it.id == "h_other_user" })
        assertTrue(db.sleepSessionDao().getAllActiveForUser("user_alpha").any { it.id == "h_cloud_1" })

        // Repeated restore must skip duplicates cleanly
        val secondRestore = manager.restoreFromCloud(expectedUid = "user_alpha").getOrThrow()
        assertEquals(0, secondRestore.totalRestored)
        assertTrue(secondRestore.duplicatesSkipped >= 1)
    }

    @Test
    fun `json export import round trips safely prevents duplicates rejects bad schema and escapes csv formulas`() =
        runBlocking {
            db.healthMetricDao().upsert(
                healthMetric(id = "h_exp_1", userId = "user_alpha", value = 72.0, note = "=SUM(A1:A2)")
            )
            db.nutritionLogDao().upsert(
                nutritionLog(id = "n_exp_1", userId = "user_alpha", title = "+MALICIOUS_CELL")
            )
            db.userSettingsDao().upsert(
                UserSettingsEntity(
                    userId = "user_alpha",
                    displayName = "Anika",
                    preferredLanguage = "en",
                    themeMode = "LIGHT",
                    unitSystem = "METRIC",
                    syncStatus = SyncStatus.SYNCED,
                    updatedAtMillis = 1_735_000_000_000L
                )
            )

            val bundle = manager.buildPersonalDataBundle("user_alpha")
            assertFalse(bundle.privatePhotosIncluded)

            val csv = BackupEngine.buildPersonalDataCsv(bundle)
            assertTrue(csv.contains("'=SUM(A1:A2)"))
            assertTrue(csv.contains("'+MALICIOUS_CELL"))

            val json = BackupEngine.buildPersonalDataJson(bundle)
            assertTrue(BackupEngine.parsePersonalDataJson("{\"bad\":true}", "user_beta").isFailure)

            // Offline device migration into user_beta
            val importFirst = manager.importPersonalDataJson(json, targetUid = "user_beta", isGuest = true).getOrThrow()
            assertEquals(2, importFirst.totalRestored)
            assertEquals(0, importFirst.duplicatesSkipped)
            assertEquals(1, db.healthMetricDao().getAllForUser("user_beta").size)

            // Re-importing same file skips all duplicates
            val importSecond = manager.importPersonalDataJson(json, targetUid = "user_beta", isGuest = true).getOrThrow()
            assertEquals(0, importSecond.totalRestored)
            assertEquals(2, importSecond.duplicatesSkipped)
        }

    @Test
    fun `account deletion keeps local records on cloud error and isolates deletion to target user`() = runBlocking {
        File(tempPhotosDir, "scan_1.jpg").writeBytes(byteArrayOf(9, 8, 7))
        db.healthMetricDao().upsertAll(
            listOf(
                healthMetric(id = "h_a", userId = "user_alpha", value = 7.0),
                healthMetric(id = "h_b", userId = "user_beta", value = 8.0)
            )
        )
        db.nutritionLogDao().upsert(nutritionLog(id = "n_a", userId = "user_alpha", title = "Dal Bhat"))

        // 1. If cloud deletion fails, local records MUST stay intact
        fakeGateway.failDeleteAll = true
        val failedDelete = manager.deleteAccountAndData(expectedUid = "user_alpha", isGuest = false)
        assertFalse(failedDelete.localRecordsCleared)
        assertNotNull(failedDelete.errorMessage)
        assertEquals(1, db.healthMetricDao().getAllForUser("user_alpha").size)
        assertEquals(1, manager.countLocalPrivatePhotos())

        // 2. When cloud deletion succeeds, clear ONLY user_alpha rows & report reauth honestly
        fakeGateway.failDeleteAll = false
        fakeGateway.deletedCloudCount = 2
        val reauthEx = mockRecentLoginException()
        authDeleteResult = Result.failure(reauthEx)

        val okDelete = manager.deleteAccountAndData(expectedUid = "user_alpha", isGuest = false)
        assertTrue(okDelete.localRecordsCleared)
        assertEquals(2, okDelete.cloudDeletedCount)
        assertEquals(1, okDelete.privatePhotosCleared)
        assertFalse(okDelete.authAccountDeleted)
        assertTrue(okDelete.requiresReauthentication)

        // user_alpha wiped, user_beta completely untouched
        assertTrue(db.healthMetricDao().getAllForUser("user_alpha").isEmpty())
        assertTrue(db.nutritionLogDao().getAllForUser("user_alpha").isEmpty())
        assertEquals(1, db.healthMetricDao().getAllForUser("user_beta").size)
        assertEquals(0, manager.countLocalPrivatePhotos())
    }

    private fun mockRecentLoginException(): FirebaseAuthRecentLoginRequiredException {
        return FirebaseAuthRecentLoginRequiredException("ERROR_REQUIRES_RECENT_LOGIN", "Please sign in again.")
    }

    private fun healthMetric(
        id: String,
        userId: String,
        value: Double,
        note: String? = null,
        status: String = SyncStatus.SYNCED
    ) = HealthMetricEntity(
        id = id,
        userId = userId,
        metricType = "SLEEP_HOURS",
        value = value,
        secondaryValue = null,
        unit = "hrs",
        note = note,
        source = "MANUAL",
        syncStatus = status,
        recordedAtMillis = 1_735_000_000_000L
    )

    private fun nutritionLog(
        id: String,
        userId: String,
        title: String,
        status: String = SyncStatus.SYNCED
    ) = NutritionLogEntity(
        id = id,
        userId = userId,
        title = title,
        mealType = "LUNCH",
        calories = 450.0,
        proteinGrams = 18.0,
        carbsGrams = 60.0,
        fatGrams = 12.0,
        fiberGrams = 6.0,
        servingSize = "1 bowl",
        waterMl = null,
        note = null,
        syncStatus = status,
        recordedAtMillis = 1_735_000_000_000L
    )

    private fun activityLog(
        id: String,
        userId: String,
        title: String,
        status: String = SyncStatus.SYNCED
    ) = ActivityLogEntity(
        id = id,
        userId = userId,
        title = title,
        activityType = "WALKING",
        durationMinutes = 30,
        steps = 3200,
        distanceKm = 2.4,
        caloriesBurned = 140.0,
        source = "MANUAL",
        note = null,
        syncStatus = status,
        recordedAtMillis = 1_735_000_000_000L
    )

    private class FakeBackupCloudGateway : BackupCloudGateway {
        var profile: UserProfileDto? = null
        val healthStore = linkedMapOf<String, HealthMetricDto>()
        val nutritionStore = linkedMapOf<String, NutritionLogDto>()
        val activityStore = linkedMapOf<String, ActivityLogDto>()
        var failNextUpserts = false
        var failDeleteAll = false
        var deletedCloudCount = 0
        var upsertCallCount = 0

        override suspend fun fetchProfile(): Result<UserProfileDto?> = Result.success(profile)

        override suspend fun fetchHealthMetrics(): Result<List<HealthMetricDto>> =
            Result.success(healthStore.values.toList())

        override suspend fun fetchNutritionLogs(): Result<List<NutritionLogDto>> =
            Result.success(nutritionStore.values.toList())

        override suspend fun fetchActivityLogs(): Result<List<ActivityLogDto>> =
            Result.success(activityStore.values.toList())

        override suspend fun upsertHealthMetric(entity: HealthMetricEntity): Result<Unit> {
            upsertCallCount += 1
            if (failNextUpserts) return Result.failure(IllegalStateException("Network unavailable"))
            healthStore[entity.id] = HealthMetricDto(
                id = entity.id,
                userId = entity.userId,
                metricType = entity.metricType,
                value = entity.value,
                secondaryValue = entity.secondaryValue,
                unit = entity.unit,
                note = entity.note,
                source = entity.source,
                createdAt = Timestamp(Date(entity.recordedAtMillis))
            )
            return Result.success(Unit)
        }

        override suspend fun upsertNutritionLog(entity: NutritionLogEntity): Result<Unit> {
            upsertCallCount += 1
            if (failNextUpserts) return Result.failure(IllegalStateException("Network unavailable"))
            nutritionStore[entity.id] = NutritionLogDto(
                id = entity.id,
                userId = entity.userId,
                title = entity.title,
                mealType = entity.mealType,
                calories = entity.calories,
                proteinGrams = entity.proteinGrams,
                carbsGrams = entity.carbsGrams,
                fatGrams = entity.fatGrams,
                fiberGrams = entity.fiberGrams,
                servingSize = entity.servingSize,
                waterMl = entity.waterMl,
                note = entity.note,
                createdAt = Timestamp(Date(entity.recordedAtMillis))
            )
            return Result.success(Unit)
        }

        override suspend fun upsertActivityLog(entity: ActivityLogEntity): Result<Unit> {
            upsertCallCount += 1
            if (failNextUpserts) return Result.failure(IllegalStateException("Network unavailable"))
            activityStore[entity.id] = ActivityLogDto(
                id = entity.id,
                userId = entity.userId,
                title = entity.title,
                activityType = entity.activityType,
                durationMinutes = entity.durationMinutes,
                steps = entity.steps,
                distanceKm = entity.distanceKm,
                caloriesBurned = entity.caloriesBurned,
                source = entity.source,
                note = entity.note,
                createdAt = Timestamp(Date(entity.recordedAtMillis))
            )
            return Result.success(Unit)
        }

        override suspend fun deleteHealthMetric(docId: String): Result<Unit> {
            healthStore.remove(docId)
            return Result.success(Unit)
        }

        override suspend fun deleteNutritionLog(docId: String): Result<Unit> {
            nutritionStore.remove(docId)
            return Result.success(Unit)
        }

        override suspend fun deleteActivityLog(docId: String): Result<Unit> {
            activityStore.remove(docId)
            return Result.success(Unit)
        }

        override suspend fun upsertSettings(settings: UserSettingsEntity): Result<Unit> {
            if (failNextUpserts) return Result.failure(IllegalStateException("Network unavailable"))
            profile = UserProfileDto(
                userId = settings.userId,
                displayName = settings.displayName,
                preferredLanguage = settings.preferredLanguage,
                themeMode = settings.themeMode,
                unitSystem = settings.unitSystem,
                updatedAt = Timestamp(Date(settings.updatedAtMillis))
            )
            return Result.success(Unit)
        }

        override suspend fun deleteAllUserCloudData(): Result<Int> {
            if (failDeleteAll) return Result.failure(IllegalStateException("Cloud unavailable"))
            healthStore.clear()
            nutritionStore.clear()
            activityStore.clear()
            profile = null
            return Result.success(deletedCloudCount)
        }
    }
}
