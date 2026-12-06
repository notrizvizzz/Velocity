package com.velocity.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.velocity.app.data.local.SettingsStore
import com.velocity.app.data.local.VelocityDatabase
import com.velocity.app.engine.DownloadController
import com.velocity.app.engine.MultiPartDownloader
import com.velocity.app.engine.SpeedHistoryTracker

class AppContainer(context: Context) {
    val database: VelocityDatabase = VelocityDatabase.getInstance(context)
    val settingsStore: SettingsStore = SettingsStore(context)
    val speedTracker: SpeedHistoryTracker = SpeedHistoryTracker()
    val downloader: MultiPartDownloader = MultiPartDownloader(context, database.downloadDao())
    val controller: DownloadController = DownloadController(context, database.downloadDao())
}

class VelocityApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val activeChannel = NotificationChannel(
                CHANNEL_ACTIVE,
                "Active Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live multi-thread download speed and progress"
                setShowBadge(false)
            }

            val completeChannel = NotificationChannel(
                CHANNEL_COMPLETE,
                "Completed Downloads",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when downloads finish"
            }

            nm.createNotificationChannel(activeChannel)
            nm.createNotificationChannel(completeChannel)
        }
    }

    companion object {
        const val CHANNEL_ACTIVE = "velocity_downloads_active"
        const val CHANNEL_COMPLETE = "velocity_downloads_complete"
    }
}
