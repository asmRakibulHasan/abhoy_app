package com.example.abhoy.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

const val EMERGENCY_NUMBER = "999"

/** Opens the dialer with the number filled in. The user sees it and presses Call. */
fun Context.dial(phone: String) = open(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))

fun Context.openSmsApp(phones: List<String>, text: String) =
    open(Intent(Intent.ACTION_SENDTO, "smsto:${phones.joinToString(";")}".toUri()).putExtra("sms_body", text))

fun Context.openInMaps(lat: Double, lon: Double, label: String) =
    open(Intent(Intent.ACTION_VIEW, "geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})".toUri()))

fun Context.openWeb(url: String) = open(Intent(Intent.ACTION_VIEW, url.toUri()))

/** False if the phone has no app for this, as on tablets without a dialer. */
private fun Context.open(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
