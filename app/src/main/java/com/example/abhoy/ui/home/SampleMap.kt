package com.example.abhoy.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.abhoy.R

private class Pin(@DrawableRes val icon: Int, val x: Float, val y: Float)

private val pins = listOf(
    Pin(R.drawable.ic_police, 0.38f, 0.24f),
    Pin(R.drawable.ic_police, 0.12f, 0.40f),
    Pin(R.drawable.ic_fire, 0.52f, 0.46f),
    Pin(R.drawable.ic_hospital, 0.72f, 0.34f),
    Pin(R.drawable.ic_hospital, 0.86f, 0.62f),
)

// Start and end points as fractions of the map size, then width in dp.
private val roads = listOf(
    floatArrayOf(0f, 0.30f, 0.65f, 0f, 9f),
    floatArrayOf(0f, 0.55f, 1f, 0.82f, 14f),
    floatArrayOf(0.60f, 0f, 1f, 0.60f, 16f),
    floatArrayOf(0.05f, 0.28f, 0.24f, 1f, 9f),
    floatArrayOf(0.32f, 0.12f, 0.50f, 0.70f, 9f),
    floatArrayOf(0.40f, 0.40f, 0.78f, 0.27f, 7f),
    floatArrayOf(0.80f, 0.30f, 0.66f, 1f, 8f),
)

/** Drawn stand-in for the real map. It shows no real places. */
@Composable
fun SampleMap(modifier: Modifier = Modifier) {
    val road = MaterialTheme.colorScheme.surface
    BoxWithConstraints(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        Canvas(Modifier.fillMaxSize()) {
            roads.forEach { (x1, y1, x2, y2, width) ->
                drawLine(
                    color = road,
                    start = Offset(x1 * size.width, y1 * size.height),
                    end = Offset(x2 * size.width, y2 * size.height),
                    strokeWidth = width.dp.toPx()
                )
            }
        }
        pins.forEach { pin ->
            Image(
                painter = painterResource(pin.icon),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = maxWidth * pin.x - 14.dp, y = maxHeight * pin.y - 14.dp)
                    .size(28.dp)
            )
        }
    }
}
