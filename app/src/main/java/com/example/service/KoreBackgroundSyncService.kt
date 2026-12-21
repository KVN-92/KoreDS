package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.system.SystemPermissionsManager

object KoreNotificationHelper {
    const val CHANNEL_SYNC = "koreds_sync_progress"
    const val CHANNEL_UPDATES = "koreds_updates"
    const val NOTIFICATION_ID_SYNC = 4101
    const val NOTIFICATION_ID_UPDATE = 4102
    const val NOTIFICATION_ID_COMPLETE = 4103

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val syncChannel = NotificationChannel(
            CHANNEL_SYNC,
            "Downloads & Artwork Scraping",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Live progress for background RomM ROM downloads and Libretro artwork scraping"
            setShowBadge(false)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "KoreDS App Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when a new KoreDS GitHub Release or Pre-Release is available"
        }

        nm.createNotificationChannel(syncChannel)
        nm.createNotificationChannel(updatesChannel)
    }

    fun buildSyncNotification(
        context: Context,
        title: String,
        subtitle: String,
        progress: Int,
        max: Int,
        indeterminate: Boolean
    ): Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_SYNC)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .setProgress(max.coerceAtLeast(1), progress.coerceIn(0, max.coerceAtLeast(1)), indeterminate)
            .build()
    }

    fun postUpdateAvailableNotification(
        context: Context,
        versionTitle: String,
        tagName: String,
        isPreRelease: Boolean
    ) {
        if (!SystemPermissionsManager(context).hasNotificationPermission()) return
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelLabel = if (isPreRelease) "Pre-Release" else "Release"
        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("KoreDS $channelLabel Available")
            .setContentText("$versionTitle ($tagName) is ready to download in KoreDS.")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID_UPDATE, notification) }
    }

    fun postJobCompletedNotification(context: Context, title: String, body: String) {
        if (!SystemPermissionsManager(context).hasNotificationPermission()) return
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_SYNC)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID_COMPLETE, notification) }
    }
}

/**
 * Lightweight dataSync Foreground Service that runs strictly while RomM ROM downloads or
 * Libretro batch artwork scraping are active, keeping clamshell background jobs resilient.
 */
class KoreBackgroundSyncService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "KoreDS Background Sync"
                val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "Running in background…"
                val progress = intent?.getIntExtra(EXTRA_PROGRESS, 0) ?: 0
                val max = intent?.getIntExtra(EXTRA_MAX, 100) ?: 100
                val indeterminate = intent?.getBooleanExtra(EXTRA_INDETERMINATE, true) ?: true

                val notification = KoreNotificationHelper.buildSyncNotification(
                    context = this,
                    title = title,
                    subtitle = subtitle,
                    progress = progress,
                    max = max,
                    indeterminate = indeterminate
                )

                val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                } else {
                    0
                }
                runCatching {
                    ServiceCompat.startForeground(
                        this,
                        KoreNotificationHelper.NOTIFICATION_ID_SYNC,
                        notification,
                        serviceType
                    )
                }.onFailure {
                    stopSelf()
                }
                return START_NOT_STICKY
            }
        }
    }

    companion object {
        private const val ACTION_UPDATE = "com.example.action.SYNC_UPDATE"
        private const val ACTION_STOP = "com.example.action.SYNC_STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_PROGRESS = "extra_progress"
        private const val EXTRA_MAX = "extra_max"
        private const val EXTRA_INDETERMINATE = "extra_indeterminate"

        fun updateProgress(
            context: Context,
            title: String,
            subtitle: String,
            progress: Int,
            max: Int,
            indeterminate: Boolean
        ) {
            val intent = Intent(context, KoreBackgroundSyncService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_PROGRESS, progress)
                putExtra(EXTRA_MAX, max)
                putExtra(EXTRA_INDETERMINATE, indeterminate)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, KoreBackgroundSyncService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.stopService(intent)
            }
        }
    }
}
