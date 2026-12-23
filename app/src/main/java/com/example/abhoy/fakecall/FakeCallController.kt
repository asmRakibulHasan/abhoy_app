package com.example.abhoy.fakecall

import android.Manifest.permission.POST_NOTIFICATIONS
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.emergency.hasPermission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val RING_MILLIS = 45_000L

private const val CHANNEL = "incoming_call"
private const val NOTIFICATION_ID = 3

data class FakeCall(val name: String, val phase: Phase, val sinceMillis: Long) {
    enum class Phase { Scheduled, Ringing, Answered }
}

/** Rings like a phone call. The alarm carries the name, so it works even if Android ended the app meanwhile. */
class FakeCallController(private val app: AbhoyApplication) {
    private val state = MutableStateFlow<FakeCall?>(null)
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(app)

    val call: StateFlow<FakeCall?> = state.asStateFlow()

    /** Android 13 and later show and ring nothing without this permission. */
    fun canRing() = notifications.areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || app.hasPermission(POST_NOTIFICATIONS))

    fun schedule(name: String, delayMillis: Long) {
        val at = System.currentTimeMillis() + delayMillis
        state.value = FakeCall(name, FakeCall.Phase.Scheduled, at)
        val alarm = alarmIntent(name)
        try {
            AlarmManagerCompat.setExactAndAllowWhileIdle(alarms, AlarmManager.RTC_WAKEUP, at, alarm)
        } catch (e: SecurityException) {
            // Exact alarms can be switched off on Android 12. The call then comes a little late.
            Log.w("FakeCallController", "Exact alarm refused", e)
            AlarmManagerCompat.setAndAllowWhileIdle(alarms, AlarmManager.RTC_WAKEUP, at, alarm)
        }
    }

    fun cancelScheduled() {
        alarms.cancel(alarmIntent(""))
        state.value = null
    }

    @SuppressLint("MissingPermission") // canRing() checks it.
    fun ring(name: String) {
        if (!canRing()) {
            state.value = null
            return
        }
        state.value = FakeCall(name, FakeCall.Phase.Ringing, System.currentTimeMillis())
        createChannel()
        notifications.notify(NOTIFICATION_ID, notification(name))
    }

    fun answer() {
        notifications.cancel(NOTIFICATION_ID)
        state.value = state.value?.copy(phase = FakeCall.Phase.Answered, sinceMillis = System.currentTimeMillis())
    }

    fun end() {
        notifications.cancel(NOTIFICATION_ID)
        state.value = null
    }

    private fun createChannel() {
        val sound = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_MAX)
                .setName(app.text(R.string.incoming_call))
                .setSound(Settings.System.DEFAULT_RINGTONE_URI, sound)
                .setVibrationEnabled(true)
                .setVibrationPattern(longArrayOf(0, 1000, 1000))
                .build()
        )
    }

    private fun notification(name: String): Notification {
        val decline = PendingIntent.getBroadcast(
            app, 1, receiverIntent(FakeCallReceiver.ACTION_DECLINE), PendingIntent.FLAG_IMMUTABLE
        )
        val caller = Person.Builder().setName(name).setImportant(true).build()
        return NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_fake_call)
            .setContentText(app.text(R.string.incoming_call))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setTimeoutAfter(RING_MILLIS)
            // Opens the call screen by itself when the phone is locked.
            .setFullScreenIntent(screenIntent(0, null), true)
            .setStyle(NotificationCompat.CallStyle.forIncomingCall(caller, decline, screenIntent(1, FakeCallActivity.ACTION_ANSWER)))
            .build()
            // Repeats the ringtone until the call is answered, declined or missed.
            .apply { flags = flags or Notification.FLAG_INSISTENT }
    }

    private fun screenIntent(requestCode: Int, action: String?) = PendingIntent.getActivity(
        app,
        requestCode,
        Intent(app, FakeCallActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE
    )

    private fun alarmIntent(name: String) = PendingIntent.getBroadcast(
        app,
        0,
        receiverIntent(FakeCallReceiver.ACTION_RING).putExtra(FakeCallReceiver.EXTRA_NAME, name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun receiverIntent(action: String) = Intent(app, FakeCallReceiver::class.java).setAction(action)
}
