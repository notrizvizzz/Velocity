package com.velocity.app.engine

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.velocity.app.MainActivity
import com.velocity.app.R
import com.velocity.app.VelocityApp
import com.velocity.app.data.model.DownloadStatus
import com.velocity.app.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeSpeeds = ConcurrentHashMap<String, Long>()
    private var maxConcurrent = 3
    private var concurrencySemaphore = Semaphore(maxConcurrent)

    private val app: VelocityApp
        get() = application as VelocityApp

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            app.container.settingsStore.settings.collect { settings ->
                if (settings.maxSimultaneousDownloads != maxConcurrent) {
                    maxConcurrent = settings.maxSimultaneousDownloads.coerceIn(1, 5)
                    concurrencySemaphore = Semaphore(maxConcurrent)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val downloadId = intent?.getStringExtra(EXTRA_DOWNLOAD_ID)

        ensureForeground()

        when (action) {
            ACTION_START, ACTION_RESUME -> {
                if (!downloadId.isNullOrBlank()) {
                    enqueueDownload(downloadId)
                }
            }
            ACTION_PAUSE -> {
                if (!downloadId.isNullOrBlank()) {
                    pauseDownload(downloadId)
                }
            }
            ACTION_PAUSE_ALL -> {
                activeJobs.keys.toList().forEach { pauseDownload(it) }
            }
            ACTION_CANCEL -> {
                if (!downloadId.isNullOrBlank()) {
                    cancelDownload(downloadId)
                }
            }
            ACTION_PROCESS_QUEUE -> {
                serviceScope.launch {
                    val queued = app.container.database.downloadDao().getActiveOrQueued()
                    queued.forEach { enqueueDownload(it.id) }
                    checkStopSelf()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun ensureForeground() {
        val notification = buildSummaryNotification(
            title = "Velocity Engine Active",
            subtitle = "Preparing multi-thread connections...",
            progress = -1
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    private fun enqueueDownload(downloadId: String) {
        if (activeJobs.containsKey(downloadId)) return

        val job = serviceScope.launch {
            val dao = app.container.database.downloadDao()
            val entity = dao.getById(downloadId)
            if (entity == null) {
                activeJobs.remove(downloadId)
                checkStopSelf()
                return@launch
            }

            if (entity.wifiOnly && !isOnWifi()) {
                dao.update(
                    entity.copy(
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = "Waiting for Wi-Fi connection"
                    )
                )
                activeJobs.remove(downloadId)
                checkStopSelf()
                return@launch
            }

            dao.update(entity.copy(status = DownloadStatus.QUEUED.name, errorMessage = null))
            updateSummaryNotification()

            try {
                concurrencySemaphore.withPermit {
                    app.container.downloader.download(downloadId) { id, speed ->
                        if (speed <= 0L) {
                            activeSpeeds.remove(id)
                        } else {
                            activeSpeeds[id] = speed
                        }
                        val totalSpeed = activeSpeeds.values.sum()
                        app.container.speedTracker.pushSpeed(totalSpeed)
                        updateSummaryNotification()
                    }
                }
                val finished = dao.getById(downloadId)
                if (finished?.statusEnum == DownloadStatus.COMPLETED) {
                    postCompletionNotification(finished.fileName, finished.totalBytes)
                }
            } finally {
                activeSpeeds.remove(downloadId)
                activeJobs.remove(downloadId)
                app.container.speedTracker.pushSpeed(activeSpeeds.values.sum())
                checkStopSelf()
            }
        }
        activeJobs[downloadId] = job
    }

    private fun pauseDownload(downloadId: String) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        activeSpeeds.remove(downloadId)
        serviceScope.launch {
            val dao = app.container.database.downloadDao()
            val item = dao.getById(downloadId)
            if (item != null && item.statusEnum != DownloadStatus.COMPLETED) {
                dao.update(
                    item.copy(
                        status = DownloadStatus.PAUSED.name,
                        speedBytesPerSec = 0L,
                        etaSeconds = -1L
                    )
                )
            }
            app.container.speedTracker.pushSpeed(activeSpeeds.values.sum())
            checkStopSelf()
        }
    }

    private fun cancelDownload(downloadId: String) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        activeSpeeds.remove(downloadId)
        serviceScope.launch {
            val dao = app.container.database.downloadDao()
            val item = dao.getById(downloadId)
            if (item != null && item.tempPartPath.isNotBlank()) {
                runCatching { java.io.File(item.tempPartPath).delete() }
            }
            dao.deleteById(downloadId)
            app.container.speedTracker.pushSpeed(activeSpeeds.values.sum())
            checkStopSelf()
        }
    }

    private suspend fun checkStopSelf() {
        if (activeJobs.isEmpty()) {
            app.container.speedTracker.resetIfIdle()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else {
            updateSummaryNotification()
        }
    }

    private fun updateSummaryNotification() {
        serviceScope.launch {
            val all = app.container.database.downloadDao().observeAll().first()
            val active = all.filter {
                it.statusEnum == DownloadStatus.DOWNLOADING ||
                    it.statusEnum == DownloadStatus.FETCHING_META ||
                    it.statusEnum == DownloadStatus.QUEUED
            }
            if (active.isEmpty()) return@launch

            val totalSpeed = active.sumOf { it.speedBytesPerSec }
            val avgProgress = if (active.any { it.totalBytes > 0L }) {
                val known = active.filter { it.totalBytes > 0L }
                val totalB = known.sumOf { it.totalBytes }.coerceAtLeast(1L)
                val doneB = known.sumOf { it.downloadedBytes }
                ((doneB * 100L) / totalB).toInt().coerceIn(0, 100)
            } else -1

            val title = if (active.size == 1) {
                active.first().fileName
            } else {
                "${active.size} active downloads"
            }
            val subtitle = "${Formatters.formatSpeed(totalSpeed)} • ${active.first().threadCount} threads"

            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(
                FOREGROUND_NOTIFICATION_ID,
                buildSummaryNotification(title, subtitle, avgProgress)
            )
        }
    }

    private fun buildSummaryNotification(
        title: String,
        subtitle: String,
        progress: Int
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseAllIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DownloadService::class.java).apply { action = ACTION_PAUSE_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, VelocityApp.CHANNEL_ACTIVE)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setProgress(100, progress.coerceAtLeast(0), progress < 0)
            .addAction(android.R.drawable.ic_media_pause, "Pause All", pauseAllIntent)
            .build()
    }

    private fun postCompletionNotification(fileName: String, totalBytes: Long) {
        val openIntent = PendingIntent.getActivity(
            this,
            fileName.hashCode(),
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, VelocityApp.CHANNEL_COMPLETE)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Download Complete")
            .setContentText("$fileName (${Formatters.formatBytes(totalBytes)})")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(fileName.hashCode(), notification)
    }

    private fun isOnWifi(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val FOREGROUND_NOTIFICATION_ID = 7001
        const val EXTRA_DOWNLOAD_ID = "extra_download_id"

        const val ACTION_START = "com.velocity.app.ACTION_START"
        const val ACTION_RESUME = "com.velocity.app.ACTION_RESUME"
        const val ACTION_PAUSE = "com.velocity.app.ACTION_PAUSE"
        const val ACTION_PAUSE_ALL = "com.velocity.app.ACTION_PAUSE_ALL"
        const val ACTION_CANCEL = "com.velocity.app.ACTION_CANCEL"
        const val ACTION_PROCESS_QUEUE = "com.velocity.app.ACTION_PROCESS_QUEUE"

        fun start(context: Context, downloadId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DOWNLOAD_ID, downloadId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pause(context: Context, downloadId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_DOWNLOAD_ID, downloadId)
            }
            context.startService(intent)
        }

        fun cancel(context: Context, downloadId: String) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_DOWNLOAD_ID, downloadId)
            }
            context.startService(intent)
        }
    }
}
