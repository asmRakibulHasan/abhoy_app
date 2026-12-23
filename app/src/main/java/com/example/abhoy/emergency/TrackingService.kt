package com.example.abhoy.emergency

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.text.format.DateFormat
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.MainActivity
import com.example.abhoy.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date

private const val CHANNEL = "tracking"
private const val NOTIFICATION_ID = 2
private const val ACTION_STOP = "stop"

// Time for the closing message after the hour is over.
private const val WAKE_LOCK_MARGIN_MILLIS = 60_000L

/** Keeps the phone awake while the location is shared, and shows it with a Stop button. */
class TrackingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as AbhoyApplication
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "abhoy:tracking")
            .apply { setReferenceCounted(false) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val tracking = app.tracking.tracking.value
        if (intent?.action == ACTION_STOP) {
            app.tracking.stop()
            return START_NOT_STICKY
        }
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(tracking), type)
        } catch (e: RuntimeException) {
            Log.w("TrackingService", "Could not run in the foreground", e)
            stopSelf()
            return START_NOT_STICKY
        }
        wakeLock.acquire(TRACK_DURATION_MILLIS + WAKE_LOCK_MARGIN_MILLIS)
        scope.launch {
            app.tracking.tracking.first { it == null }
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock.release()
    }

    private fun notification(tracking: Tracking?): Notification {
        val end = DateFormat.getTimeFormat(this).format(Date(tracking?.endsAtMillis ?: System.currentTimeMillis()))
        val stop = PendingIntent.getService(
            this, 0, Intent(this, TrackingService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_track)
            .setContentTitle(app.text(R.string.tracking_notification))
            .setContentText(app.text(R.string.tracking_until, end))
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(open)
            .addAction(0, app.text(R.string.stop), stop)
            .build()
    }

    companion object {
        fun start(app: AbhoyApplication) {
            NotificationManagerCompat.from(app).createNotificationChannel(
                NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(app.text(R.string.track_me))
                    .build()
            )
            try {
                ContextCompat.startForegroundService(app, Intent(app, TrackingService::class.java))
            } catch (e: IllegalStateException) {
                Log.w("TrackingService", "Could not start", e)
            }
        }
    }
}
