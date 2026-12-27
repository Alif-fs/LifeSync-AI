package com.example.wear.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WearHeartRateDao {
    @Query("SELECT * FROM wear_heart_rate ORDER BY recordedAtMillis DESC LIMIT 25")
    fun observeRecent(): Flow<List<WearHeartRateEntity>>

    @Query("SELECT * FROM wear_heart_rate ORDER BY recordedAtMillis DESC LIMIT 1")
    fun observeLatest(): Flow<WearHeartRateEntity?>

    @Query("SELECT * FROM wear_heart_rate ORDER BY recordedAtMillis DESC LIMIT 1")
    suspend fun getLatest(): WearHeartRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WearHeartRateEntity)

    @Query("UPDATE wear_heart_rate SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)
}

@Dao
interface WearStepsDao {
    @Query("SELECT * FROM wear_steps WHERE dayKey = :dayKey LIMIT 1")
    fun observeForDay(dayKey: String): Flow<WearStepRecordEntity?>

    @Query("SELECT * FROM wear_steps WHERE dayKey = :dayKey LIMIT 1")
    suspend fun getForDay(dayKey: String): WearStepRecordEntity?

    @Query("SELECT * FROM wear_steps ORDER BY dayKey DESC LIMIT 14")
    fun observeHistory(): Flow<List<WearStepRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: WearStepRecordEntity)

    @Query("UPDATE wear_steps SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)
}

@Dao
interface WearExerciseDao {
    @Query("SELECT * FROM wear_exercise_sessions ORDER BY startMillis DESC LIMIT 20")
    fun observeRecent(): Flow<List<WearExerciseSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: WearExerciseSessionEntity)

    @Query("UPDATE wear_exercise_sessions SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)
}

@Dao
interface WearSleepDao {
    @Query("SELECT * FROM wear_sleep_summaries ORDER BY endMillis DESC LIMIT 1")
    fun observeLatest(): Flow<WearSleepSummaryEntity?>

    @Query("SELECT * FROM wear_sleep_summaries ORDER BY endMillis DESC LIMIT 7")
    fun observeRecent(): Flow<List<WearSleepSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: WearSleepSummaryEntity)
}

@Dao
interface WearHydrationDao {
    @Query("SELECT * FROM wear_hydration_entries WHERE dayKey = :dayKey AND deletedLocally = 0 ORDER BY recordedAtMillis DESC")
    fun observeTodayEntries(dayKey: String): Flow<List<WearHydrationEntryEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM wear_hydration_entries WHERE dayKey = :dayKey AND deletedLocally = 0")
    fun observeTodayTotalMl(dayKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM wear_hydration_entries WHERE dayKey = :dayKey AND deletedLocally = 0")
    suspend fun getTodayTotalMl(dayKey: String): Int

    @Query("SELECT * FROM wear_hydration_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WearHydrationEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WearHydrationEntryEntity)

    @Query("UPDATE wear_hydration_entries SET deletedLocally = 1, syncStatus = :syncStatus WHERE id = :id")
    suspend fun markDeletedLocally(id: String, syncStatus: String = WearSyncStatus.PENDING)

    @Query("UPDATE wear_hydration_entries SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)
}

@Dao
interface WearSyncQueueDao {
    @Query("SELECT * FROM wear_sync_queue ORDER BY originalTimestampMillis ASC")
    fun observeAll(): Flow<List<WearSyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM wear_sync_queue WHERE status IN ('PENDING', 'IN_PROGRESS')")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM wear_sync_queue WHERE status = 'FAILED'")
    fun observeFailedCount(): Flow<Int>

    @Query("SELECT lastError FROM wear_sync_queue WHERE lastError IS NOT NULL ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeLastError(): Flow<String?>

    @Query("SELECT * FROM wear_sync_queue WHERE entityType = :entityType AND entityId = :entityId LIMIT 1")
    suspend fun getByEntity(entityType: String, entityId: String): WearSyncQueueEntity?

    @Query("SELECT * FROM wear_sync_queue WHERE queueId = :queueId LIMIT 1")
    suspend fun getByQueueId(queueId: String): WearSyncQueueEntity?

    @Query(
        """
        SELECT * FROM wear_sync_queue
        WHERE status IN ('PENDING', 'FAILED')
          AND retryCount < maxRetries
          AND nextRetryAtMillis <= :nowMillis
        ORDER BY originalTimestampMillis ASC
        LIMIT 40
        """
    )
    suspend fun getEligibleJobs(nowMillis: Long): List<WearSyncQueueEntity>

    @Query("SELECT * FROM wear_sync_queue ORDER BY originalTimestampMillis ASC")
    suspend fun getAll(): List<WearSyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: WearSyncQueueEntity)

    @Query("UPDATE wear_sync_queue SET status = :status WHERE queueId = :queueId")
    suspend fun updateStatus(queueId: String, status: String)

    @Query(
        """
        UPDATE wear_sync_queue
        SET status = 'FAILED',
            retryCount = :retryCount,
            lastError = :error,
            nextRetryAtMillis = :nextRetryAtMillis
        WHERE queueId = :queueId
        """
    )
    suspend fun markFailed(
        queueId: String,
        retryCount: Int,
        error: String?,
        nextRetryAtMillis: Long
    )

    @Query("UPDATE wear_sync_queue SET status = 'PENDING', nextRetryAtMillis = 0, lastError = NULL WHERE status = 'FAILED'")
    suspend fun resetFailed()

    @Query("DELETE FROM wear_sync_queue WHERE queueId = :queueId")
    suspend fun deleteByQueueId(queueId: String)
}

@Dao
interface WearSettingsDao {
    @Query("SELECT * FROM wear_settings WHERE id = 'local' LIMIT 1")
    fun observe(): Flow<WearSettingsEntity?>

    @Query("SELECT * FROM wear_settings WHERE id = 'local' LIMIT 1")
    suspend fun get(): WearSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: WearSettingsEntity)
}
