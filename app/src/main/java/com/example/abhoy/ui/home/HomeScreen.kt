package com.example.abhoy.ui.home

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.abhoy.R
import com.example.abhoy.ui.theme.SosRed
import com.example.abhoy.ui.theme.SosRing

private enum class HomeAction(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Police(R.string.police, R.drawable.ic_police),
    Fire(R.string.fire_service, R.drawable.ic_fire),
    Hospital(R.string.hospital, R.drawable.ic_hospital),
    FakeCall(R.string.fake_call, R.drawable.ic_fake_call),
    Safe(R.string.safe, R.drawable.ic_safe),
    TrackMe(R.string.track_me, R.drawable.ic_track),
}

private val SosSize = 120.dp
private val SheetHeight = 400.dp

@Composable
fun HomeScreen(showMessage: (String) -> Unit) {
    val sosMessage = stringResource(R.string.sos_not_ready)
    val locationMessage = stringResource(R.string.feature_not_ready, stringResource(R.string.my_location))

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The map takes the space the controls leave free. Short screens scroll.
        val mapHeight = (maxHeight - SheetHeight).coerceAtLeast(220.dp)

        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SampleMap(Modifier.fillMaxWidth().height(mapHeight + 24.dp))
            Box(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        stringResource(R.string.sample_map),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = { showMessage(locationMessage) },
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
                                val message = stringResource(R.string.feature_not_ready, name)
                                ActionTile(name, action.icon, { showMessage(message) }, Modifier.weight(1f))
                            }
                        }
                    }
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
            }
            SosButton(
                onClick = { showMessage(sosMessage) },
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
