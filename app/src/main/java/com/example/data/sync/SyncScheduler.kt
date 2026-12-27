package com.example.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.LifeSyncDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/**
 * Schedules real WorkManager background synchronization jobs requiring network connectivity.
 */
class SyncScheduler(private val context: Context) {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context.applicationContext)

    private val connectedConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun enqueueImmediateSync(userId: String) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(connectedConstraints)
            .setInputData(workDataOf(SyncWorker.KEY_USER_ID to userId))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .addTag(TAG_SYNC)
            .build()

        workManager.enqueueUniqueWork(
            uniqueImmediateWorkName(userId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun schedulePeriodicSync(userId: String, wifiOnly: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15L, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setInputData(workDataOf(SyncWorker.KEY_USER_ID to userId))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .addTag(TAG_SYNC)
            .build()

        workManager.enqueueUniquePeriodicWork(
            uniquePeriodicWorkName(userId),
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicSync(userId: String) {
        workManager.cancelUniqueWork(uniquePeriodicWorkName(userId))
    }

    fun cancelAllUserSyncWork(userId: String) {
        workManager.cancelUniqueWork(uniqueImmediateWorkName(userId))
        workManager.cancelUniqueWork(uniquePeriodicWorkName(userId))
    }

    suspend fun retryFailedJobs(userId: String) {
        val db = LifeSyncDatabase.getInstance(context.applicationContext)
        db.syncQueueDao().resetFailedForUser(userId)
        enqueueImmediateSync(userId)
    }

    fun observeIsSyncRunning(userId: String): Flow<Boolean> {
        return workManager.getWorkInfosForUniqueWorkFlow(uniqueImmediateWorkName(userId))
            .map { infos ->
                infos.any { it.state == WorkInfo.State.RUNNING }
            }
    }

    private fun uniqueImmediateWorkName(userId: String) = "lifesync_sync_now_$userId"
    private fun uniquePeriodicWorkName(userId: String) = "lifesync_sync_periodic_$userId"

    companion object {
        const val TAG_SYNC = "lifesync_cloud_sync"
    }
}
