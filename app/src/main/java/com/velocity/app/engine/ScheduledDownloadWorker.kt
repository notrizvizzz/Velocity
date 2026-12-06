package com.velocity.app.engine

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.velocity.app.VelocityApp
import com.velocity.app.data.model.DownloadStatus
import java.util.concurrent.TimeUnit

class ScheduledDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val downloadId = inputData.getString(KEY_DOWNLOAD_ID) ?: return Result.failure()
        val app = applicationContext as VelocityApp
        val dao = app.container.database.downloadDao()
        val entity = dao.getById(downloadId) ?: return Result.success()

        if (entity.statusEnum == DownloadStatus.SCHEDULED || entity.statusEnum == DownloadStatus.QUEUED) {
            dao.update(entity.copy(status = DownloadStatus.QUEUED.name))
            DownloadService.start(applicationContext, downloadId)
        }
        return Result.success()
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"

        fun schedule(
            context: Context,
            downloadId: String,
            triggerAtMillis: Long,
            wifiOnly: Boolean
        ) {
            val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1000L)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .build()

            val request = OneTimeWorkRequestBuilder<ScheduledDownloadWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_DOWNLOAD_ID to downloadId))
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "velocity_sched_$downloadId",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context, downloadId: String) {
            WorkManager.getInstance(context).cancelUniqueWork("velocity_sched_$downloadId")
        }
    }
}
