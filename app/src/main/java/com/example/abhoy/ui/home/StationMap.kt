package com.example.abhoy.ui.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.MotionEvent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.abhoy.R
import com.example.abhoy.data.Station
import com.example.abhoy.data.StationType
import com.example.abhoy.emergency.Fix
import com.google.gson.JsonObject
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val STYLES = "https://tiles.openfreemap.org/styles"
private const val STATIONS = "stations"
private const val POSITION = "position"
private const val TYPE = "type"
private const val PIN_SIZE_DP = 28

// Shows all of Bangladesh until the position is known.
private val bangladesh = LatLng(23.75, 90.35)
private const val COUNTRY_ZOOM = 5.6
private const val STREET_ZOOM = 13.5
private const val FIRST_RETRY_MILLIS = 5_000L
private const val LAST_RETRY_MILLIS = 20_000L

private val StationType.icon
    get() = when (this) {
        StationType.Police -> R.drawable.ic_police
        StationType.Fire -> R.drawable.ic_fire
        StationType.Hospital -> R.drawable.ic_hospital
    }

/**
 * Street map with every station and the user's position. Tiles need internet.
 * [onLoaded] gets false when the map cannot be drawn.
 * A new [centerRequest] value moves the camera to [position].
 */
@Composable
fun StationMap(
    stations: List<Station>,
    position: Fix?,
    centerRequest: Int,
    bottomInset: Dp,
    onLoaded: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnLoaded by rememberUpdatedState(onLoaded)
    val dark = isSystemInDarkTheme()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val inset = with(LocalDensity.current) { bottomInset.roundToPx() }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val view = remember {
        MapLibre.getInstance(context)
        ScrollSafeMapView(context).apply {
            onCreate(null)
            addOnDidFailLoadingMapListener { currentOnLoaded(false) }
            getMapAsync {
                // The required credits are shown by HomeScreen, because the sheet covers this corner.
                it.uiSettings.isAttributionEnabled = false
                it.uiSettings.isLogoEnabled = false
                it.uiSettings.isCompassEnabled = false
                it.uiSettings.isRotateGesturesEnabled = false
                it.uiSettings.isTiltGesturesEnabled = false
                it.moveCamera(CameraUpdateFactory.newLatLngZoom(bangladesh, COUNTRY_ZOOM))
                map = it
            }
        }
    }
    FollowLifecycle(view)
    AndroidView(factory = { view }, modifier = modifier)

    LaunchedEffect(map, dark) {
        style = null
        val loadedMap = map ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Without internet MapLibre reports no error and does not try again, so do both here.
            var wait = FIRST_RETRY_MILLIS
            while (style == null) {
                loadedMap.setStyle("$STYLES/${if (dark) "dark" else "positron"}") {
                    it.addStationLayers(context)
                    style = it
                    currentOnLoaded(true)
                }
                delay(wait)
                if (style == null) currentOnLoaded(false)
                wait = (wait * 2).coerceAtMost(LAST_RETRY_MILLIS)
            }
        }
    }
    LaunchedEffect(style, stations) {
        style?.getSourceAs<GeoJsonSource>(STATIONS)?.setGeoJson(stations.toFeatures())
    }
    LaunchedEffect(style, position) {
        if (position != null) {
            style?.getSourceAs<GeoJsonSource>(POSITION)
                ?.setGeoJson(Point.fromLngLat(position.longitude, position.latitude))
        }
    }
    LaunchedEffect(map, position != null, centerRequest, inset) {
        map?.moveCamera(CameraUpdateFactory.paddingTo(0.0, 0.0, 0.0, inset.toDouble()))
        if (position != null) {
            map?.moveCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(position.latitude, position.longitude), STREET_ZOOM)
            )
        }
    }
}

/** Keeps the page from scrolling while a finger moves the map. */
private class ScrollSafeMapView(context: Context) : MapView(context) {
    @SuppressLint("ClickableViewAccessibility") // Clicks still go to MapView.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true)
        return super.onTouchEvent(event)
    }
}

@Composable
private fun FollowLifecycle(view: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, view) {
        // A new observer first gets the events up to the current state, so onStart is not missed.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStop()
            view.onDestroy()
        }
    }
}

private fun Style.addStationLayers(context: Context) {
    val size = (PIN_SIZE_DP * context.resources.displayMetrics.density).toInt()
    StationType.entries.forEach {
        addImage(it.name, ContextCompat.getDrawable(context, it.icon)!!.toBitmap(size, size))
    }
    addSource(GeoJsonSource(STATIONS))
    addSource(GeoJsonSource(POSITION))
    // Pins that would overlap are left out until the user zooms in.
    addLayer(SymbolLayer(STATIONS, STATIONS).withProperties(iconImage(get(TYPE))))
    addLayer(
        CircleLayer(POSITION, POSITION).withProperties(
            circleRadius(8f),
            circleColor(Color.rgb(0x1A, 0x73, 0xE8)),
            circleStrokeColor(Color.WHITE),
            circleStrokeWidth(3f)
        )
    )
}

private fun List<Station>.toFeatures() = FeatureCollection.fromFeatures(
    map { station ->
        Feature.fromGeometry(
            Point.fromLngLat(station.lon, station.lat),
            JsonObject().apply { addProperty(TYPE, station.type.name) }
        )
    }
)
