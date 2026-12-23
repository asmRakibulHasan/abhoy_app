package com.example.abhoy.ui.home

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.SEND_SMS
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.abhoy.R
import com.example.abhoy.data.StationType
import com.example.abhoy.emergency.AlertKind
import com.example.abhoy.emergency.Tracking
import com.example.abhoy.emergency.hasPermission
import com.example.abhoy.emergency.recipients
import com.example.abhoy.ui.nearby.NearbySheet
import com.example.abhoy.ui.openWeb
import com.example.abhoy.ui.theme.SosRed
import com.example.abhoy.ui.theme.SosRing
import java.util.Date

private enum class HomeAction(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Police(R.string.police, R.drawable.ic_police),
    Fire(R.string.fire_service, R.drawable.ic_fire),
    Hospital(R.string.hospital, R.drawable.ic_hospital),
    FakeCall(R.string.fake_call, R.drawable.ic_fake_call),
    Safe(R.string.safe, R.drawable.ic_safe),
    TrackMe(R.string.track_me, R.drawable.ic_track),
}

private enum class HomeDialog { NoContacts, ConfirmSafe, ExplainPermissions, SmsBlocked, Track, FakeCall }

private enum class SetupProblem(@StringRes val label: Int) {
    Sms(R.string.setup_sms),
    Location(R.string.setup_location),
}

private val emergencyPermissions = arrayOf(SEND_SMS, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

private fun Context.permissionProblem() = when {
    !hasPermission(SEND_SMS) -> SetupProblem.Sms
    !hasPermission(ACCESS_COARSE_LOCATION) -> SetupProblem.Location
    else -> null
}

/** False once Android stops showing the permission question. Only app settings can change it then. */
private fun Activity.canAskAgain() = emergencyPermissions.any {
    !hasPermission(it) && ActivityCompat.shouldShowRequestPermissionRationale(this, it)
}

private fun Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
}

private val SosSize = 120.dp
private val SheetHeight = 400.dp

@Composable
fun HomeScreen(
    onOpenProfile: () -> Unit,
    showMessage: (String) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val profile = viewModel.profile
    val contactCount = profile?.recipients()?.size ?: 0
    var dialog by rememberSaveable { mutableStateOf<HomeDialog?>(null) }
    var pending by rememberSaveable { mutableStateOf<AlertKind?>(null) }
    var problem by remember { mutableStateOf<SetupProblem?>(null) }
    val tracking by viewModel.trackingController.tracking.collectAsStateWithLifecycle()
    val fakeCall by viewModel.fakeCallController.call.collectAsStateWithLifecycle()
    val trackRefused = stringResource(R.string.track_refused)
    val fakeCallRefused = stringResource(R.string.fake_call_refused)

    // Contacts and permissions can change on other screens, so check again on every return.
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        problem = context.permissionProblem()
        onPauseOrDispose {}
    }

    val send: (AlertKind) -> Unit = { kind ->
        if (profile != null) {
            if (kind == AlertKind.Sos) viewModel.alerts.startSos(profile) else viewModel.alerts.startSafe(profile)
        }
    }
    val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        problem = context.permissionProblem()
        viewModel.locate()
        val kind = pending
        pending = null
        if (kind != null) {
            // Without SMS permission this opens the SMS app instead.
            send(kind)
        } else if (problem == SetupProblem.Sms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android blocks SMS for apps installed from a downloaded file until the user allows it in settings.
            dialog = HomeDialog.SmsBlocked
        } else if (problem != null && activity != null && !activity.canAskAgain()) {
            context.openAppSettings()
        }
    }
    val request: (AlertKind) -> Unit = { kind ->
        when {
            profile == null -> Unit
            contactCount == 0 -> dialog = HomeDialog.NoContacts
            kind == AlertKind.Safe && dialog != HomeDialog.ConfirmSafe -> dialog = HomeDialog.ConfirmSafe
            !context.hasPermission(SEND_SMS) -> {
                pending = kind
                dialog = HomeDialog.ExplainPermissions
            }
            else -> {
                dialog = null
                send(kind)
            }
        }
    }

    viewModel.openList?.let { type ->
        NearbySheet(
            type = type,
            state = viewModel.nearby,
            onAllowLocation = { dialog = HomeDialog.ExplainPermissions },
            onRetry = { viewModel.locate() },
            onCalled = { name -> viewModel.logCall(type, name) },
            onDismiss = { viewModel.openList = null }
        )
    }

    when (dialog) {
        HomeDialog.NoContacts -> MessageDialog(
            title = stringResource(R.string.no_contacts_title),
            text = stringResource(R.string.no_contacts_text),
            confirm = stringResource(R.string.add_contact),
            onConfirm = {
                dialog = null
                onOpenProfile()
            },
            onDismiss = { dialog = null }
        )
        HomeDialog.ConfirmSafe -> MessageDialog(
            title = stringResource(R.string.safe_title),
            text = pluralStringResource(R.plurals.safe_text, contactCount, contactCount),
            confirm = stringResource(R.string.send),
            onConfirm = { request(AlertKind.Safe) },
            onDismiss = { dialog = null }
        )
        HomeDialog.ExplainPermissions -> MessageDialog(
            title = stringResource(R.string.permission_title),
            text = stringResource(R.string.permission_text),
            confirm = stringResource(R.string.continue_label),
            onConfirm = {
                dialog = null
                permissions.launch(emergencyPermissions)
            },
            onDismiss = {
                dialog = null
                pending = null
            }
        )
        HomeDialog.SmsBlocked -> MessageDialog(
            title = stringResource(R.string.sms_blocked_title),
            text = stringResource(R.string.sms_blocked_text),
            confirm = stringResource(R.string.open_settings),
            onConfirm = {
                dialog = null
                context.openAppSettings()
            },
            onDismiss = { dialog = null }
        )
        HomeDialog.Track -> TrackDialog(
            active = tracking != null,
            contactCount = contactCount,
            onStart = { profile?.let(viewModel.trackingController::start) },
            onStop = viewModel.trackingController::stop,
            onRefused = { showMessage(trackRefused) },
            onDismiss = { dialog = null }
        )
        HomeDialog.FakeCall -> FakeCallDialog(
            call = fakeCall,
            controller = viewModel.fakeCallController,
            onRefused = { showMessage(fakeCallRefused) },
            onDismiss = { dialog = null }
        )
        null -> Unit
    }

    var mapLoaded by remember { mutableStateOf<Boolean?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The map takes the space the controls leave free. Short screens scroll.
        val mapHeight = (maxHeight - SheetHeight).coerceAtLeast(220.dp)

        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            StationMap(
                stations = viewModel.stations,
                position = viewModel.position,
                centerRequest = viewModel.centerRequest,
                bottomInset = SosSize / 2 + 24.dp,
                onLoaded = { mapLoaded = it },
                modifier = Modifier.fillMaxWidth().height(mapHeight + 24.dp)
            )
            Box(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp)) {
                Surface(
                    onClick = { context.openWeb("https://www.openstreetmap.org/copyright") },
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.TopStart).padding(end = 60.dp)
                ) {
                    Text(
                        stringResource(if (mapLoaded == false) R.string.map_offline else R.string.map_credits),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = {
                        if (context.hasPermission(ACCESS_COARSE_LOCATION)) {
                            viewModel.locate(center = true)
                        } else {
                            dialog = HomeDialog.ExplainPermissions
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.align(Alignment.TopEnd).size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_my_location), stringResource(R.string.my_location))
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 6.dp,
                modifier = Modifier.padding(top = mapHeight).fillMaxWidth().heightIn(min = SheetHeight)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = SosSize / 2 + 16.dp, bottom = 12.dp)
                ) {
                    HomeAction.entries.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { action ->
                                val name = stringResource(action.label)
                                val onClick = {
                                    when (action) {
                                        HomeAction.Police -> viewModel.openList = StationType.Police
                                        HomeAction.Fire -> viewModel.openList = StationType.Fire
                                        HomeAction.Hospital -> viewModel.openList = StationType.Hospital
                                        HomeAction.Safe -> request(AlertKind.Safe)
                                        HomeAction.FakeCall -> dialog = HomeDialog.FakeCall
                                        HomeAction.TrackMe -> if (profile != null) {
                                            dialog = if (contactCount == 0) HomeDialog.NoContacts else HomeDialog.Track
                                        }
                                    }
                                }
                                ActionTile(name, action.icon, onClick, Modifier.weight(1f))
                            }
                        }
                    }
                    val sharing = tracking
                    when {
                        sharing != null -> TrackingBanner(sharing) { dialog = HomeDialog.Track }
                        profile != null && contactCount == 0 -> SetupBanner(R.string.setup_contacts, onOpenProfile)
                        problem != null -> SetupBanner(problem!!.label) { dialog = HomeDialog.ExplainPermissions }
                        else -> StatusBanner()
                    }
                }
            }
            SosButton(
                onClick = { request(AlertKind.Sos) },
                modifier = Modifier.align(Alignment.TopCenter).offset(y = mapHeight - SosSize / 2)
            )
        }
    }
}

@Composable
private fun SosButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.sos_description)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = SosRed,
        contentColor = Color.White,
        border = BorderStroke(9.dp, SosRing),
        shadowElevation = 8.dp,
        modifier = modifier.size(SosSize).semantics { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.sos),
                fontSize = 29.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

@Composable
private fun ActionTile(label: String, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = modifier.heightIn(min = 116.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
        ) {
            Image(painterResource(icon), contentDescription = null, Modifier.size(38.dp))
            Text(label, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun StatusBanner() {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(R.string.tracking_off),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun TrackingBanner(tracking: Tracking, onClick: () -> Unit) {
    val format = DateFormat.getTimeFormat(LocalContext.current)
    val time = { millis: Long -> format.format(Date(millis)) }
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = if (tracking.failed) colors.errorContainer else colors.secondaryContainer,
        contentColor = if (tracking.failed) colors.onErrorContainer else colors.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(10.dp)) {
            Text(stringResource(R.string.tracking_until, time(tracking.endsAtMillis)), fontWeight = FontWeight.Medium)
            val last = tracking.lastSentMillis
            Text(
                when {
                    tracking.failed -> stringResource(R.string.tracking_failed)
                    last != null -> stringResource(R.string.tracking_last, time(last))
                    else -> stringResource(R.string.alert_sending)
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SetupBanner(@StringRes text: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(text),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(14.dp)
        )
    }
}
