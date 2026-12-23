package com.example.abhoy.emergency

import java.util.Locale
import java.util.concurrent.TimeUnit

class Fix(val latitude: Double, val longitude: Double, val timeMillis: Long) {
    val coordinates get() = String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
}

private const val OLD_FIX_MINUTES = 2L
private const val MAX_NAME_LENGTH = 40

// Messages are always in English: plain letters fit one SMS, Bangla would need two or three.

fun sosMessage(name: String, fix: Fix?, nowMillis: Long): String {
    val who = name.cleaned()
    val start = if (who.isEmpty()) "SOS! I need help." else "SOS! $who needs help."
    return "$start ${place(fix, nowMillis)}"
}

fun trackMessage(name: String, fix: Fix?, nowMillis: Long, first: Boolean): String {
    val who = name.cleaned().ifEmpty { "Your contact" }
    val start = if (first) "$who shares their location for 1 hour." else "$who is here:"
    return "$start ${place(fix, nowMillis)}"
}

fun trackEndMessage(name: String) = "${name.cleaned().ifEmpty { "Your contact" }} stopped sharing their location."

private fun place(fix: Fix?, nowMillis: Long): String {
    if (fix == null) return "Location not available."
    val link = String.format(Locale.US, "https://maps.google.com/?q=%.5f,%.5f", fix.latitude, fix.longitude)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(nowMillis - fix.timeMillis)
    val age = when {
        minutes < OLD_FIX_MINUTES -> ""
        minutes < 120 -> " (location is $minutes min old)"
        else -> " (location is ${minutes / 60} hours old)"
    }
    return "$link$age"
}

fun safeMessage(name: String): String {
    val who = name.cleaned()
    return if (who.isEmpty()) "I am safe now. I no longer need help." else "$who is safe now and no longer needs help."
}

private fun String.cleaned() = trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH)
