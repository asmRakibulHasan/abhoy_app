package com.example.abhoy.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import com.example.abhoy.R
import com.example.abhoy.emergency.Alert
import com.example.abhoy.emergency.AlertKind
import com.example.abhoy.emergency.AlertPhase
import com.example.abhoy.emergency.Recipient
import com.example.abhoy.emergency.SendStatus
import com.example.abhoy.ui.theme.SosRed

/** Covers the whole screen while an alert runs and until its result is closed. */
@Composable
fun AlertScreen(alert: Alert, onCancel: () -> Unit, onRetry: () -> Unit, onClose: () -> Unit) {
    Dialog(
        // Back never cancels a running alert, because it is easy to press by accident.
        onDismissRequest = { if (!alert.running) onClose() },
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val phase = alert.phase
        val countdown = phase is AlertPhase.Countdown
        val view = LocalView.current
        val darkIcons = !countdown && !isSystemInDarkTheme()
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = darkIcons
            }
        }
        Surface(
            color = if (countdown) SosRed else MaterialTheme.colorScheme.background,
            contentColor = if (countdown) Color.White else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                when (phase) {
                    is AlertPhase.Countdown -> CountdownContent(phase.seconds, onCancel)
                    AlertPhase.Locating -> {
                        CircularProgressIndicator()
                        Title(stringResource(R.string.alert_locating))
                    }
                    else -> ResultContent(alert, onRetry, onClose)
                }
            }
        }
    }
}

@Composable
private fun CountdownContent(seconds: Int, onCancel: () -> Unit) {
    Title(stringResource(R.string.alert_countdown))
    Text(
        seconds.toString(),
        fontSize = 120.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
    )
    Button(
        onClick = onCancel,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SosRed),
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
    ) {
        Text(stringResource(R.string.cancel), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ResultContent(alert: Alert, onRetry: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val phones = alert.recipients.filter { it.status != SendStatus.Sent }.map { it.phone }
    val sent = alert.recipients.size - phones.size
    val needsApp = alert.phase == AlertPhase.NeedsSmsApp

    if (needsApp) LaunchedEffect(alert.text) { context.openSmsApp(phones, alert.text) }

    Title(
        stringResource(
            when {
                needsApp -> R.string.alert_needs_app
                alert.running -> R.string.alert_sending
                sent == 0 -> R.string.alert_none_sent
                phones.isNotEmpty() -> R.string.alert_some_sent
                alert.kind == AlertKind.Sos -> R.string.alert_sos_sent
                else -> R.string.alert_safe_sent
            }
        )
    )
    if (!needsApp) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                alert.recipients.forEach { RecipientRow(it) }
            }
        }
    }
    Text(
        alert.text,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (alert.running) return

    if (!needsApp && phones.isNotEmpty()) {
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.retry))
        }
    }
    if (phones.isNotEmpty()) {
        OutlinedButton(
            onClick = { context.openSmsApp(phones, alert.text) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        ) { Text(stringResource(R.string.open_sms_app)) }
    }
    if (alert.kind == AlertKind.Sos) {
        Button(
            onClick = { context.dialEmergency() },
            colors = ButtonDefaults.buttonColors(containerColor = SosRed, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        ) { Text(stringResource(R.string.call_999)) }
    }
    TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) }
}

@Composable
private fun RecipientRow(recipient: Recipient) {
    val (label, color) = when (recipient.status) {
        SendStatus.Sending -> R.string.status_sending to MaterialTheme.colorScheme.onSurfaceVariant
        SendStatus.Sent -> R.string.status_sent to MaterialTheme.colorScheme.secondary
        SendStatus.Failed -> R.string.status_failed to MaterialTheme.colorScheme.error
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 52.dp)) {
        Column(Modifier.weight(1f)) {
            if (recipient.name.isNotEmpty()) Text(recipient.name, fontWeight = FontWeight.Medium)
            Text(recipient.phone, style = MaterialTheme.typography.bodyMedium)
        }
        Text(stringResource(label), color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        }
    )
}

@Composable
fun MessageDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private fun Context.openSmsApp(phones: List<String>, text: String) =
    open(Intent(Intent.ACTION_SENDTO, "smsto:${phones.joinToString(";")}".toUri()).putExtra("sms_body", text))

/** Opens the dialer. Android does not let normal apps call emergency numbers directly. */
private fun Context.dialEmergency() = open(Intent(Intent.ACTION_DIAL, "tel:999".toUri()))

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Tablets may have no SMS or phone app. The numbers and the text stay visible.
    }
}
