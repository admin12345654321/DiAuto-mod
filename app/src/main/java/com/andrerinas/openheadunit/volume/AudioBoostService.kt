package com.andrerinas.openheadunit.volume

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.andrerinas.openheadunit.App
import com.andrerinas.openheadunit.R
import com.andrerinas.openheadunit.main.MainActivity
import com.andrerinas.openheadunit.utils.AppLog
import com.andrerinas.openheadunit.utils.Settings

/**
 * Keeps [VolumeBoostEngine] alive while the boost is switched on.
 *
 * The effect itself lives in the audio server, but the per-app switching and the effect handle
 * belong to this process, so a foreground service is what keeps them from being frozen or reaped
 * while the user is driving with, say, the navi app on screen.
 */
class AudioBoostService : Service() {

    private var monitor: ForegroundAppMonitor? = null

    override fun onCreate() {
        super.onCreate()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, createNotification())
            }
        } catch (e: Exception) {
            AppLog.e("AudioBoostService: startForeground failed", e)
            stopSelf()
            return
        }

        VolumeBoostEngine.start(this)

        val m = ForegroundAppMonitor(applicationContext) { pkg ->
            VolumeBoostEngine.onForegroundPackageChanged(pkg)
        }
        monitor = m
        if (m.hasPermission()) {
            m.start()
        } else {
            AppLog.w("AudioBoostService: usage access not granted, per-app switching disabled")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val settings = Settings(this)
        if (!settings.audioBoostEnabled) {
            stopSelf()
            return START_NOT_STICKY
        }
        VolumeBoostEngine.refresh()
        monitor?.let { if (it.hasPermission() && VolumeBoostEngine.isRunning()) it.start() }
        return START_STICKY
    }

    override fun onDestroy() {
        monitor?.stop()
        monitor = null
        VolumeBoostEngine.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification(): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            else PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, App.defaultChannel)
            .setSmallIcon(R.drawable.ic_stat_aa)
            .setContentTitle(getString(R.string.audio_boost_notification_title))
            .setContentText(getString(R.string.audio_boost_notification_text))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 4
        const val ACTION_STOP = "com.andrerinas.openheadunit.ACTION_STOP_AUDIO_BOOST"

        fun start(context: Context) {
            val intent = Intent(context, AudioBoostService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                AppLog.e("AudioBoostService: could not start", e)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, AudioBoostService::class.java))
            } catch (e: Exception) {
                AppLog.e("AudioBoostService: could not stop", e)
            }
        }
    }
}
