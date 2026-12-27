package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.preferences.AppLanguage
import com.example.data.foodscanner.FoodImageAnalyzer
import com.example.data.foodscanner.FoodImageProcessor
import com.example.data.foodscanner.FoodScanAnalysisResult
import com.example.data.foodscanner.FoodScanValidationError
import com.example.data.foodscanner.PreparedFoodImage
import com.example.data.foodscanner.ScannedFoodItem
import com.example.data.foodscanner.UncertaintyLevel
import com.example.data.local.LifeSyncDatabase
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SyncStatus
import com.example.data.remote.MealType
import com.example.data.repository.FoodRepository
import com.example.data.repository.SyncQueueRepository
import com.example.viewmodel.ConfirmedMealWriter
import com.example.viewmodel.FoodScannerErrorType
import com.example.viewmodel.FoodScannerUiState
import com.example.viewmodel.FoodScannerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoodScannerRobolectricTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: LifeSyncDatabase
    private lateinit var syncQueueRepo: SyncQueueRepository
    private lateinit var foodRepo: FoodRepository
    private lateinit var realRoomWriter: ConfirmedMealWriter

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LifeSyncDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
        syncQueueRepo = SyncQueueRepository(db)
        foodRepo = FoodRepository(db, syncQueueRepo)
        realRoomWriter = ConfirmedMealWriter { title, mealType, calories, protein, carbs, fat, fiber, serving, note ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            foodRepo.saveFoodLocally(
                id = id,
                userId = "user-1",
                title = title,
                mealType = mealType.name,
                calories = calories,
                proteinGrams = protein,
                carbsGrams = carbs,
                fatGrams = fat,
                fiberGrams = fiber,
                servingSize = serving,
                note = note,
                recordedAtMillis = now
            )
            db.nutritionLogDao().upsert(
                NutritionLogEntity(
                    id = id,
                    userId = "user-1",
                    title = title,
                    mealType = mealType.name,
                    calories = calories,
                    proteinGrams = protein,
                    carbsGrams = carbs,
                    fatGrams = fat,
                    fiberGrams = fiber,
                    servingSize = serving,
                    waterMl = null,
                    note = note,
                    syncStatus = SyncStatus.PENDING,
                    recordedAtMillis = now
                )
            )
            Result.success(id)
        }
    }

    @After
    fun teardown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun fakePreparedImage(): PreparedFoodImage {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        return PreparedFoodImage(
            bitmap = bitmap,
            jpegBytes = ByteArray(128) { 1 },
            width = 64,
            height = 64,
            sizeBytes = 128
        )
    }

    private fun sampleAnalysis(): FoodScanAnalysisResult = FoodScanAnalysisResult(
        mealSummaryTitle = "Beef Tehari & Salad",
        suggestedMealType = MealType.DINNER,
        items = listOf(
            ScannedFoodItem(
                id = "item-1",
                name = "Beef Tehari",
                banglaName = "গরুর তেহারি",
                servingSize = "1 plate (~300g)",
                baseCalories = 540.0,
                baseProteinGrams = 22.0,
                baseCarbsGrams = 62.0,
                baseFatGrams = 22.0,
                baseFiberGrams = 3.0,
                uncertainty = UncertaintyLevel.HIGH,
                uncertaintyNote = "Oil and beef ratio vary significantly.",
                isBengaliDish = true
            ),
            ScannedFoodItem(
                id = "item-2",
                name = "Cucumber Salad",
                banglaName = "শসার সালাদ",
                servingSize = "1 small bowl",
                baseCalories = 25.0,
                baseProteinGrams = 1.0,
                baseCarbsGrams = 5.0,
                baseFatGrams = 0.0,
                baseFiberGrams = 2.0,
                uncertainty = UncertaintyLevel.LOW,
                uncertaintyNote = "Low calorie variation.",
                isBengaliDish = false
            )
        ),
        overallUncertainty = UncertaintyLevel.HIGH,
        overallDisclaimer = "Visual estimates cannot measure exact weight or oil.",
        noFoodDetected = false,
        modelUsed = "gemini-4-hydrogen",
        isConfirmedByUser = false
    )

    @Test
    fun `image processor decodes resizes and validates uploaded JPEG`() = runTest {
        val tempFile = File(context.cacheDir, "test_food_upload.jpg")
        val sourceBitmap = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        FileOutputStream(tempFile).use { out ->
            sourceBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        sourceBitmap.recycle()

        val result = FoodImageProcessor.loadAndPrepare(context, Uri.fromFile(tempFile))
        tempFile.delete()

        assertTrue(result.isSuccess)
        val prepared = result.getOrThrow()
        assertTrue(prepared.width <= 1280)
        assertTrue(prepared.height <= 1280)
        assertTrue(prepared.sizeBytes in 1..FoodImageProcessor.MAX_UPLOAD_BYTES)
    }

    @Test
    fun `offline analysis fails honestly and preserves image preview`() = runTest {
        var analyzerCalled = false
        val fakeAnalyzer = object : FoodImageAnalyzer {
            override suspend fun analyzeFoodImage(bitmap: Bitmap, appLanguage: AppLanguage): Result<FoodScanAnalysisResult> {
                analyzerCalled = true
                return Result.success(sampleAnalysis())
            }
        }
        val vm = FoodScannerViewModel(mealWriter = realRoomWriter, isGuest = false, analyzer = fakeAnalyzer)
        vm.applyPreparedImageForTest(fakePreparedImage())
        vm.analyzeCurrentImage(isOnline = false, appLanguage = AppLanguage.ENGLISH)
        advanceUntilIdle()

        val state = vm.uiState.value as FoodScannerUiState.Error
        assertEquals(FoodScannerErrorType.OFFLINE, state.type)
        assertEquals(false, analyzerCalled)
        assertTrue(state.image != null)
        assertTrue(db.nutritionLogDao().getAllForUser("user-1").isEmpty())
    }

    @Test
    fun `malformed AI response surfaces validation error without saving`() = runTest {
        val failingAnalyzer = object : FoodImageAnalyzer {
            override suspend fun analyzeFoodImage(bitmap: Bitmap, appLanguage: AppLanguage): Result<FoodScanAnalysisResult> {
                return Result.failure(FoodScanValidationError.MalformedJson("Unexpected token"))
            }
        }
        val vm = FoodScannerViewModel(mealWriter = realRoomWriter, isGuest = false, analyzer = failingAnalyzer)
        vm.applyPreparedImageForTest(fakePreparedImage())
        vm.analyzeCurrentImage(isOnline = true, appLanguage = AppLanguage.ENGLISH)
        advanceUntilIdle()

        val state = vm.uiState.value as FoodScannerUiState.Error
        assertEquals(FoodScannerErrorType.MALFORMED_RESPONSE, state.type)
        assertTrue(db.foodEntryDao().getAllActiveForUser("user-1").isEmpty())
    }

    @Test
    fun `unconfirmed AI draft is never auto-saved and confirmed meal writes to Room and sync queue`() = runTest {
        val fakeAnalyzer = object : FoodImageAnalyzer {
            override suspend fun analyzeFoodImage(bitmap: Bitmap, appLanguage: AppLanguage): Result<FoodScanAnalysisResult> {
                return Result.success(sampleAnalysis())
            }
        }
        val vm = FoodScannerViewModel(mealWriter = realRoomWriter, isGuest = false, analyzer = fakeAnalyzer)
        vm.applyPreparedImageForTest(fakePreparedImage())
        vm.analyzeCurrentImage(isOnline = true, appLanguage = AppLanguage.ENGLISH)
        advanceUntilIdle()

        assertTrue(vm.uiState.value is FoodScannerUiState.Review)
        assertTrue(db.foodEntryDao().getAllActiveForUser("user-1").isEmpty())
        assertTrue(db.nutritionLogDao().getAllForUser("user-1").isEmpty())
        assertTrue(db.syncQueueDao().getAllForUser("user-1").isEmpty())

        vm.toggleItemRejected("item-2")
        vm.updateServingMultiplier("item-1", 1.5)
        vm.updateMealTitle("Dinner Beef Tehari")
        vm.confirmAndSaveMeal()
        advanceUntilIdle()

        assertTrue(vm.uiState.value is FoodScannerUiState.Saved)
        val foodEntries = db.foodEntryDao().getAllActiveForUser("user-1")
        assertEquals(1, foodEntries.size)
        assertEquals("Dinner Beef Tehari", foodEntries[0].title)
        assertEquals(810.0, foodEntries[0].calories, 0.01)
        assertEquals(4.5, foodEntries[0].fiberGrams ?: 0.0, 0.01)
        assertTrue(foodEntries[0].servingSize?.contains("1.5×") == true)

        val queued = db.syncQueueDao().getAllForUser("user-1")
        assertEquals(1, queued.size)
        assertEquals(foodEntries[0].id, queued[0].entityId)
        assertTrue(queued[0].payloadJson.contains("fiberGrams"))
        assertTrue(queued[0].payloadJson.contains("servingSize"))
    }
}
