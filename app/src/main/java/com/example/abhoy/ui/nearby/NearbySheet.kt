package com.example.abhoy.ui.nearby

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.example.abhoy.R
import com.example.abhoy.data.NearbyStation
import com.example.abhoy.data.Station
import com.example.abhoy.data.StationType
import com.example.abhoy.ui.EMERGENCY_NUMBER
import com.example.abhoy.ui.dial
import com.example.abhoy.ui.openInMaps
import com.example.abhoy.ui.theme.SosRed

/** What is known about the stations around the user. */
sealed interface NearbyState {
    data object Searching : NearbyState
    data object NoPermission : NearbyState
    data object NoLocation : NearbyState
    class Found(val stations: List<NearbyStation>) : NearbyState
}

@get:StringRes
private val StationType.title
    get() = when (this) {
        StationType.Police -> R.string.nearby_police
        StationType.Fire -> R.string.nearby_fire
        StationType.Hospital -> R.string.nearby_hospital
    }

@get:StringRes
private val StationType.unnamed
    get() = when (this) {
        StationType.Police -> R.string.unnamed_police
        StationType.Fire -> R.string.unnamed_fire
        StationType.Hospital -> R.string.unnamed_hospital
    }

/**
 * 999 always comes first. Few stations have a phone number, and those numbers are not verified.
 * Android does not tell apps whether a call was answered, so after a call this offers the next one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbySheet(
    type: StationType,
    state: NearbyState,
    onAllowLocation: () -> Unit,
    onRetry: () -> Unit,
    onCalled: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var called by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val stations = (state as? NearbyState.Found)?.stations.orEmpty()
    val next = stations.firstOrNull { it.station.phone != null && it.station.phone !in called }

    val call: (String, String) -> Unit = { phone, name ->
        if (context.dial(phone)) {
            called = called + phone
            onCalled(name)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(if (called.isEmpty()) type.title else R.string.nearby_after_call),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                    Button(
                        onClick = { call(EMERGENCY_NUMBER, EMERGENCY_NUMBER) },
                        colors = ButtonDefaults.buttonColors(containerColor = SosRed, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    ) { Text(stringResource(R.string.call_999)) }
                    if (next != null) {
                        val name = next.station.displayName()
                        OutlinedButton(
                            onClick = { call(next.station.phone!!, name) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) { Text(stringResource(R.string.call_station, name, next.distanceKm)) }
                    }
                    Text(
                        stringResource(R.string.nearby_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            when (state) {
                NearbyState.Searching -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
                }
                NearbyState.NoPermission -> item {
                    Problem(R.string.nearby_no_permission, R.string.allow_location, onAllowLocation)
                }
                NearbyState.NoLocation -> item { Problem(R.string.nearby_no_location, R.string.retry, onRetry) }
                is NearbyState.Found -> {
                    if (stations.isEmpty()) item {
                        Text(stringResource(R.string.nearby_none), Modifier.padding(vertical = 24.dp))
                    }
                    items(stations) { nearby ->
                        HorizontalDivider(Modifier.padding(top = 12.dp))
                        StationRow(nearby, call)
                    }
                }
            }
        }
    }
}

@Composable
private fun StationRow(nearby: NearbyStation, onCall: (phone: String, name: String) -> Unit) {
    val context = LocalContext.current
    val station = nearby.station
    val name = station.displayName()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.Medium)
            Text(
                stringResource(R.string.distance_km, nearby.distanceKm) + " · " +
                    (station.phone ?: stringResource(R.string.no_number)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = { context.openInMaps(station.lat, station.lon, name) }) {
            Text(stringResource(R.string.open_map))
        }
        if (station.phone != null) {
            Button(onClick = { onCall(station.phone, name) }) { Text(stringResource(R.string.call)) }
        }
    }
}

@Composable
private fun Problem(@StringRes text: Int, @StringRes action: Int, onAction: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 20.dp)) {
        Text(stringResource(text))
        OutlinedButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(action))
        }
    }
}

@Composable
private fun Station.displayName(): String {
    val bangla = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]?.language == "bn"
    return (if (bangla) nameBn ?: name else name) ?: stringResource(type.unnamed)
}
