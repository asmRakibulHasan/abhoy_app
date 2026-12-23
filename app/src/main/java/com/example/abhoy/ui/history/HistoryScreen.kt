package com.example.abhoy.ui.history

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.abhoy.R
import com.example.abhoy.data.EventOrder
import com.example.abhoy.data.EventType
import com.example.abhoy.data.HistoryEvent
import com.example.abhoy.ui.theme.EventBlue
import com.example.abhoy.ui.theme.EventGreen
import com.example.abhoy.ui.theme.EventOrange
import com.example.abhoy.ui.theme.EventRed
import com.example.abhoy.ui.theme.EventYellow
import com.example.abhoy.ui.theme.OnEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class EventStyle(@StringRes val title: Int, @DrawableRes val icon: Int, val color: Color)

private val EventType.style
    get() = when (this) {
        EventType.Medical -> EventStyle(R.string.event_medical, R.drawable.ic_cross, EventRed)
        EventType.Fire -> EventStyle(R.string.event_fire, R.drawable.ic_flame, EventYellow)
        EventType.Police -> EventStyle(R.string.event_police, R.drawable.ic_shield, EventBlue)
        EventType.Panic -> EventStyle(R.string.event_panic, R.drawable.ic_alarm, EventOrange)
        EventType.Tracking -> EventStyle(R.string.event_tracking, R.drawable.ic_my_location, EventGreen)
    }

private val EventOrder.label
    get() = when (this) {
        EventOrder.All -> R.string.filter_all
        EventOrder.Date -> R.string.filter_date
        EventOrder.Time -> R.string.filter_time
        EventOrder.Event -> R.string.filter_event
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HistoryViewModel = viewModel()
) {
    Column(Modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = { Text(stringResource(R.string.history_title), style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                }
            },
            actions = {
                IconButton(onClick = onOpenProfile) {
                    Icon(painterResource(R.drawable.ic_profile), stringResource(R.string.nav_profile))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            EventOrder.entries.forEach { order ->
                FilterChip(
                    selected = viewModel.order == order,
                    onClick = { viewModel.order = order },
                    label = { Text(stringResource(order.label)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
        val events = viewModel.events ?: return@Column
        if (events.isEmpty()) {
            Text(
                stringResource(R.string.history_empty),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(32.dp)
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            items(events, key = { it.id }) { EventCard(it) }
        }
    }
}

@Composable
private fun EventCard(event: HistoryEvent) {
    val style = event.type.style
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(style.color)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Icon(painterResource(style.icon), contentDescription = null, Modifier.size(24.dp), tint = OnEvent)
                Text(
                    stringResource(style.title).uppercase(),
                    color = OnEvent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                EventRow(R.string.label_location, event.place ?: stringResource(R.string.place_unknown), R.drawable.ic_pin)
                EventRow(R.string.label_time, formatTime(event.timeMillis))
                EventRow(
                    R.string.label_status,
                    stringResource(if (event.active) R.string.status_active else R.string.status_resolved)
                )
                EventRow(R.string.label_details, event.details)
            }
        }
    }
}

@Composable
private fun EventRow(@StringRes label: Int, value: String, @DrawableRes icon: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(14.dp), tint = Color.Unspecified)
        }
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun formatTime(timeMillis: Long): String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ENGLISH
    val date = DateFormat.getBestDateTimePattern(locale, "dMMMyyyy")
    return SimpleDateFormat("$date | hh:mm a", locale).format(Date(timeMillis))
}
