package com.example.abhoy.emergency

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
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

private const val CHANNEL = "emergency"
private const val NOTIFICATION_ID = 1

// Longer than the countdown, location search and SMS timeout together.
private const val WAKE_LOCK_MILLIS = 90_000L

/** Keeps the app awake while an alert runs, also with the screen locked. AlertController does the work. */
class EmergencyService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "abhoy:alert")
            .apply { setReferenceCounted(false) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), serviceType())
        } catch (e: RuntimeException) {
            // The alert itself keeps running. It only loses its protection in the background.
            Log.w("EmergencyService", "Could not run in the foreground", e)
            stopSelf()
            return START_NOT_STICKY
        }
        wakeLock.acquire(WAKE_LOCK_MILLIS)
        scope.launch {
            (application as AbhoyApplication).alerts.alert.first { it?.running != true }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock.release()
    }

    /** Android 14 refuses the location type without location permission. */
    private fun serviceType(): Int = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> 0
        hasPermission(ACCESS_COARSE_LOCATION) -> ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
        else -> 0
    }

    private fun notification() = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_shield)
        .setContentTitle((application as AbhoyApplication).text(R.string.app_name))
        .setContentText((application as AbhoyApplication).text(R.string.alert_notification))
        .setOngoing(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    companion object {
        fun start(app: AbhoyApplication) {
            NotificationManagerCompat.from(app).createNotificationChannel(
                NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(app.text(R.string.alert_channel))
                    .build()
            )
            try {
                ContextCompat.startForegroundService(app, Intent(app, EmergencyService::class.java))
            } catch (e: IllegalStateException) {
                Log.w("EmergencyService", "Could not start", e)
            }
        }
    }
}
