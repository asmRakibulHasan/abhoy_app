package com.example.abhoy.emergency

import android.Manifest.permission.SEND_SMS
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

private const val SEND_TIMEOUT_MILLIS = 45_000L

fun Context.hasPermission(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

fun Context.canSendSms() =
    hasPermission(SEND_SMS) && packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

class SmsSender(private val context: Context) {
    private val nextId = AtomicInteger()

    /** True once the network has accepted every part. That does not prove the contact received it. */
    suspend fun send(phone: String, text: String): Boolean =
        withTimeoutOrNull(SEND_TIMEOUT_MILLIS) { sendAndWait(phone, text) } ?: false

    private suspend fun sendAndWait(phone: String, text: String): Boolean = suspendCancellableCoroutine { result ->
        val id = nextId.incrementAndGet()
        val action = "${context.packageName}.SMS_SENT.$id"
        var waiting = 0
        var allSent = true

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) {
                if (resultCode != Activity.RESULT_OK) {
                    Log.w("SmsSender", "SMS part failed with code $resultCode")
                    allSent = false
                }
                if (--waiting == 0) {
                    context.unregisterReceiver(this)
                    if (result.isActive) result.resume(allSent)
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
        result.invokeOnCancellation { context.unregisterReceiver(receiver) }

        try {
            val sms = smsManager()
            val parts = sms.divideMessage(text)
            waiting = parts.size
            val sentIntents = parts.indices.map { part ->
                PendingIntent.getBroadcast(
                    context,
                    part,
                    Intent(action).setPackage(context.packageName),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
                )
            }
            sms.sendMultipartTextMessage(phone, null, parts, ArrayList(sentIntents), null)
        } catch (e: RuntimeException) {
            // Phones without a SIM or with SMS blocked by policy throw different exceptions here.
            Log.w("SmsSender", "SMS was not sent", e)
            context.unregisterReceiver(receiver)
            result.resume(false)
        }
    }

    /** Uses the default SIM when a dual-SIM phone is set to ask every time. */
    private fun smsManager(): SmsManager {
        val chosen = SubscriptionManager.getDefaultSmsSubscriptionId()
        val id = if (chosen != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            chosen
        } else {
            SubscriptionManager.getDefaultSubscriptionId()
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java).createForSubscriptionId(id)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getSmsManagerForSubscriptionId(id)
        }
    }
}
