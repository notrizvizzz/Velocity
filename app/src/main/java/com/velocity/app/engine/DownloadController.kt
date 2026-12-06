package com.velocity.app.engine

import android.content.Context
import com.velocity.app.data.local.DownloadDao
import com.velocity.app.data.model.DownloadEntity
import com.velocity.app.data.model.DownloadStatus
import com.velocity.app.data.model.FileCategory
import com.velocity.app.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DownloadController(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun startNewDownload(
        url: String,
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        threadCount: Int,
        wifiOnly: Boolean,
        destinationTreeUri: String?,
        destinationLabel: String,
        headers: Map<String, String>,
        scheduledAtMillis: Long?
    ) {
        val cleanName = Formatters.sanitizeFileName(fileName)
        val category = FileCategory.classify(cleanName, mimeType).name
        val isScheduled = scheduledAtMillis != null && scheduledAtMillis > System.currentTimeMillis() + 5000L

        val entity = DownloadEntity(
            url = url,
            fileName = cleanName,
            mimeType = mimeType.ifBlank { "application/octet-stream" },
            category = category,
            totalBytes = totalBytes,
            threadCount = threadCount.coerceIn(1, 16),
            status = if (isScheduled) DownloadStatus.SCHEDULED.name else DownloadStatus.QUEUED.name,
            destinationTreeUri = destinationTreeUri,
            destinationLabel = destinationLabel,
            scheduledAtMillis = if (isScheduled) scheduledAtMillis else null,
            wifiOnly = wifiOnly,
            headersJson = ChunkSerializer.encodeHeaders(headers)
        )

        scope.launch {
            downloadDao.upsert(entity)
            if (isScheduled && scheduledAtMillis != null) {
                ScheduledDownloadWorker.schedule(context, entity.id, scheduledAtMillis, wifiOnly)
            } else {
                DownloadService.start(context, entity.id)
            }
        }
    }

    fun pause(downloadId: String) {
        DownloadService.pause(context, downloadId)
    }

    fun resume(downloadId: String) {
        ScheduledDownloadWorker.cancel(context, downloadId)
        DownloadService.start(context, downloadId)
    }

    fun delete(downloadId: String) {
        ScheduledDownloadWorker.cancel(context, downloadId)
        DownloadService.cancel(context, downloadId)
    }

    fun clearCompleted() {
        scope.launch {
            downloadDao.clearCompleted()
        }
    }
}
