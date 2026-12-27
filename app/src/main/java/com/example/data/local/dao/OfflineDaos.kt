package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ActivitySessionEntity
import com.example.data.local.entity.DeviceInfoEntity
import com.example.data.local.entity.FoodEntryEntity
import com.example.data.local.entity.HeartRateRecordEntity
import com.example.data.local.entity.SleepSessionEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.local.entity.WaterEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodEntryDao {
    @Query("SELECT * FROM food_entries WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis ASC")
    suspend fun getAllActiveForUser(userId: String): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FoodEntryEntity?

    @Query("SELECT * FROM food_entries WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<FoodEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: FoodEntryEntity)

    @Query("UPDATE food_entries SET syncStatus = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE food_entries SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :id")
    suspend fun markDeletedLocally(userId: String, id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE food_entries SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM food_entries WHERE id = :id AND (syncStatus = 'SYNCED' OR deletedLocally = 1)")
    suspend fun purgeConfirmedDelete(id: String)

    @Query("DELETE FROM food_entries WHERE userId = :userId AND id = :id AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedById(userId: String, id: String)

    @Query("DELETE FROM food_entries WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface WaterEntryDao {
    @Query("SELECT * FROM water_entries WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<WaterEntryEntity>>

    @Query("SELECT * FROM water_entries WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis ASC")
    suspend fun getAllActiveForUser(userId: String): List<WaterEntryEntity>

    @Query("SELECT * FROM water_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WaterEntryEntity?

    @Query("SELECT * FROM water_entries WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<WaterEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WaterEntryEntity)

    @Query("UPDATE water_entries SET syncStatus = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE water_entries SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :id")
    suspend fun markDeletedLocally(userId: String, id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE water_entries SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM water_entries WHERE id = :id AND (syncStatus = 'SYNCED' OR deletedLocally = 1)")
    suspend fun purgeConfirmedDelete(id: String)

    @Query("DELETE FROM water_entries WHERE userId = :userId AND id = :id AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedById(userId: String, id: String)

    @Query("DELETE FROM water_entries WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface SleepSessionDao {
    @Query("SELECT * FROM sleep_sessions WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis ASC")
    suspend fun getAllActiveForUser(userId: String): List<SleepSessionEntity>

    @Query("SELECT * FROM sleep_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<SleepSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: SleepSessionEntity)

    @Query("UPDATE sleep_sessions SET syncStatus = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE sleep_sessions SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :id")
    suspend fun markDeletedLocally(userId: String, id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE sleep_sessions SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM sleep_sessions WHERE id = :id AND (syncStatus = 'SYNCED' OR deletedLocally = 1)")
    suspend fun purgeConfirmedDelete(id: String)

    @Query("DELETE FROM sleep_sessions WHERE userId = :userId AND id = :id AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedById(userId: String, id: String)

    @Query("DELETE FROM sleep_sessions WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface HeartRateRecordDao {
    @Query("SELECT * FROM heart_rate_records WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<HeartRateRecordEntity>>

    @Query("SELECT * FROM heart_rate_records WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis ASC")
    suspend fun getAllActiveForUser(userId: String): List<HeartRateRecordEntity>

    @Query("SELECT * FROM heart_rate_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): HeartRateRecordEntity?

    @Query("SELECT * FROM heart_rate_records WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<HeartRateRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: HeartRateRecordEntity)

    @Query("UPDATE heart_rate_records SET syncStatus = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE heart_rate_records SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :id")
    suspend fun markDeletedLocally(userId: String, id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE heart_rate_records SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM heart_rate_records WHERE id = :id AND (syncStatus = 'SYNCED' OR deletedLocally = 1)")
    suspend fun purgeConfirmedDelete(id: String)

    @Query("DELETE FROM heart_rate_records WHERE userId = :userId AND id = :id AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedById(userId: String, id: String)

    @Query("DELETE FROM heart_rate_records WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface ActivitySessionDao {
    @Query("SELECT * FROM activity_sessions WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<ActivitySessionEntity>>

    @Query("SELECT * FROM activity_sessions WHERE userId = :userId AND deletedLocally = 0 ORDER BY recordedAtMillis ASC")
    suspend fun getAllActiveForUser(userId: String): List<ActivitySessionEntity>

    @Query("SELECT * FROM activity_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ActivitySessionEntity?

    @Query("SELECT * FROM activity_sessions WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<ActivitySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: ActivitySessionEntity)

    @Query("UPDATE activity_sessions SET syncStatus = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE activity_sessions SET deletedLocally = 1, syncStatus = 'PENDING', updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :id")
    suspend fun markDeletedLocally(userId: String, id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE activity_sessions SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM activity_sessions WHERE id = :id AND (syncStatus = 'SYNCED' OR deletedLocally = 1)")
    suspend fun purgeConfirmedDelete(id: String)

    @Query("DELETE FROM activity_sessions WHERE userId = :userId AND id = :id AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedById(userId: String, id: String)

    @Query("DELETE FROM activity_sessions WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE userId = :userId LIMIT 1")
    fun observeByUser(userId: String): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE userId = :userId LIMIT 1")
    suspend fun getByUser(userId: String): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: UserSettingsEntity)

    @Query("UPDATE user_settings SET syncStatus = :status, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateSyncStatus(userId: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM user_settings WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface DeviceInfoDao {
    @Query("SELECT * FROM device_info WHERE userId = :userId ORDER BY lastActiveAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<DeviceInfoEntity>>

    @Query("SELECT * FROM device_info WHERE userId = :userId ORDER BY lastActiveAtMillis DESC LIMIT 1")
    suspend fun getLatestForUser(userId: String): DeviceInfoEntity?

    @Query("SELECT * FROM device_info WHERE userId = :userId ORDER BY lastActiveAtMillis DESC")
    suspend fun getAllForUser(userId: String): List<DeviceInfoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceInfoEntity)

    @Query("DELETE FROM device_info WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE userId = :userId ORDER BY originalTimestampMillis ASC")
    fun observeByUser(userId: String): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE userId = :userId")
    fun observeTotalPendingCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE userId = :userId AND status = 'FAILED'")
    fun observeFailedCount(userId: String): Flow<Int>

    @Query("SELECT lastError FROM sync_queue WHERE userId = :userId AND lastError IS NOT NULL ORDER BY nextRetryAtMillis DESC LIMIT 1")
    fun observeLastError(userId: String): Flow<String?>

    @Query(
        "SELECT * FROM sync_queue WHERE userId = :userId " +
            "AND nextRetryAtMillis <= :nowMillis " +
            "AND retryCount < maxRetries " +
            "ORDER BY originalTimestampMillis ASC"
    )
    suspend fun getEligibleJobs(userId: String, nowMillis: Long): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue WHERE userId = :userId ORDER BY originalTimestampMillis ASC")
    suspend fun getAllForUser(userId: String): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue WHERE entityType = :entityType AND entityId = :entityId LIMIT 1")
    suspend fun getByEntity(entityType: String, entityId: String): SyncQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status WHERE queueId = :queueId")
    suspend fun updateStatus(queueId: String, status: String)

    @Query(
        "UPDATE sync_queue SET status = 'FAILED', retryCount = :retryCount, " +
            "lastError = :error, nextRetryAtMillis = :nextRetryAtMillis WHERE queueId = :queueId"
    )
    suspend fun markFailed(
        queueId: String,
        retryCount: Int,
        error: String?,
        nextRetryAtMillis: Long
    )

    @Query("UPDATE sync_queue SET status = 'PENDING', retryCount = 0, lastError = NULL, nextRetryAtMillis = 0 WHERE userId = :userId AND status = 'FAILED'")
    suspend fun resetFailedForUser(userId: String)

    @Query("UPDATE sync_queue SET userId = :newUserId, status = 'PENDING', nextRetryAtMillis = 0 WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM sync_queue WHERE queueId = :queueId")
    suspend fun deleteByQueueId(queueId: String)

    @Query("DELETE FROM sync_queue WHERE entityType = :entityType AND entityId = :entityId")
    suspend fun deleteByEntity(entityType: String, entityId: String)

    @Query("DELETE FROM sync_queue WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}
