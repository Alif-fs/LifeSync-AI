package com.example.wear.data.datalayer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.wear.LifeSyncWearApp
import java.util.concurrent.TimeUnit

class WearSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? LifeSyncWearApp ?: return Result.success()
        val result = app.dataLayerManager.syncPendingQueue()
        return when {
            result.failedCount > 0 -> Result.retry()
            !result.phoneReachable -> Result.success()
            else -> Result.success()
        }
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "lifesync_wear_sync_queue"

        fun enqueueDeferredSync(context: Context, delaySeconds: Long = 0L) {
            val builder = OneTimeWorkRequestBuilder<WearSyncWorker>()
            if (delaySeconds > 0L) {
                builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            }
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_SYNC_WORK,
                ExistingWorkPolicy.REPLACE,
                builder.build()
            )
        }
    }
}
