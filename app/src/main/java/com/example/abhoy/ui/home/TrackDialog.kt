package com.example.abhoy.ui.home

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.SEND_SMS
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.abhoy.R
import com.example.abhoy.emergency.TRACK_MESSAGES_PER_CONTACT
import com.example.abhoy.emergency.canSendSms
import com.example.abhoy.emergency.hasPermission

private fun Context.canTrack() = canSendSms() && hasPermission(ACCESS_COARSE_LOCATION)

/** Asks before sharing starts or stops, and gets the permissions sharing needs. */
@Composable
fun TrackDialog(
    active: Boolean,
    contactCount: Int,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRefused: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        // Without the notification permission sharing still works. Only its Stop notification is hidden.
        if (context.canTrack()) onStart() else onRefused()
        onDismiss()
    }
    if (active) {
        MessageDialog(
            title = stringResource(R.string.track_stop_title),
            text = stringResource(R.string.track_stop_text),
            confirm = stringResource(R.string.stop),
            onConfirm = {
                onStop()
                onDismiss()
            },
            onDismiss = onDismiss
        )
    } else {
        MessageDialog(
            title = stringResource(R.string.track_title),
            text = stringResource(R.string.track_text, contactCount * TRACK_MESSAGES_PER_CONTACT),
            confirm = stringResource(R.string.start),
            onConfirm = {
                permissions.launch(
                    buildList {
                        addAll(listOf(SEND_SMS, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(POST_NOTIFICATIONS)
                    }.toTypedArray()
                )
            },
            onDismiss = onDismiss
        )
    }
}
