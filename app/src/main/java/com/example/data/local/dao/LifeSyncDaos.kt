package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.AiMessageEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.NutritionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthMetricDao {
    @Query("SELECT * FROM health_metrics WHERE userId = :userId ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<HealthMetricEntity>>

    @Query("SELECT * FROM health_metrics WHERE userId = :userId ORDER BY recordedAtMillis ASC")
    suspend fun getAllForUser(userId: String): List<HealthMetricEntity>

    @Query("SELECT COUNT(*) FROM health_metrics WHERE userId = :userId")
    fun observeCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<HealthMetricEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HealthMetricEntity)

    @Query("UPDATE health_metrics SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("UPDATE health_metrics SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("SELECT * FROM health_metrics WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<HealthMetricEntity>

    @Query("DELETE FROM health_metrics WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)

    @Query("DELETE FROM health_metrics WHERE userId = :userId AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedForUser(userId: String)

    @Query("DELETE FROM health_metrics WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface NutritionLogDao {
    @Query("SELECT * FROM nutrition_logs WHERE userId = :userId ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<NutritionLogEntity>>

    @Query("SELECT * FROM nutrition_logs WHERE userId = :userId ORDER BY recordedAtMillis ASC")
    suspend fun getAllForUser(userId: String): List<NutritionLogEntity>

    @Query("SELECT COUNT(*) FROM nutrition_logs WHERE userId = :userId")
    fun observeCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NutritionLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: NutritionLogEntity)

    @Query("UPDATE nutrition_logs SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("UPDATE nutrition_logs SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("SELECT * FROM nutrition_logs WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<NutritionLogEntity>

    @Query("DELETE FROM nutrition_logs WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)

    @Query("DELETE FROM nutrition_logs WHERE userId = :userId AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedForUser(userId: String)

    @Query("DELETE FROM nutrition_logs WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs WHERE userId = :userId ORDER BY recordedAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE userId = :userId ORDER BY recordedAtMillis ASC")
    suspend fun getAllForUser(userId: String): List<ActivityLogEntity>

    @Query("SELECT COUNT(*) FROM activity_logs WHERE userId = :userId")
    fun observeCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ActivityLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ActivityLogEntity)

    @Query("UPDATE activity_logs SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("UPDATE activity_logs SET userId = :newUserId, syncStatus = 'PENDING' WHERE userId = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getUnsyncedForUser(userId: String): List<ActivityLogEntity>

    @Query("DELETE FROM activity_logs WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)

    @Query("DELETE FROM activity_logs WHERE userId = :userId AND syncStatus = 'SYNCED'")
    suspend fun deleteSyncedForUser(userId: String)

    @Query("DELETE FROM activity_logs WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages WHERE userId = :userId ORDER BY createdAtMillis ASC")
    fun observeByUser(userId: String): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE userId = :userId ORDER BY createdAtMillis ASC")
    suspend fun getAllForUser(userId: String): List<AiMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<AiMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: AiMessageEntity)

    @Query("DELETE FROM ai_messages WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}
