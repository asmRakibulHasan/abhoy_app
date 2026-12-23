package com.example.abhoy.ui.home

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.app.Application
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.data.EventType
import com.example.abhoy.data.HistoryEvent
import com.example.abhoy.data.Profile
import com.example.abhoy.data.Station
import com.example.abhoy.data.StationType
import com.example.abhoy.data.nearby
import com.example.abhoy.emergency.Fix
import com.example.abhoy.emergency.hasPermission
import com.example.abhoy.ui.nearby.NearbyState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val LOCATE_TIMEOUT_MILLIS = 10_000L

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AbhoyApplication
    val alerts = app.alerts
    val trackingController = app.tracking
    val fakeCallController = app.fakeCall

    /** The saved profile. Null until it has been read. */
    var profile by mutableStateOf<Profile?>(null)
        private set
    var stations by mutableStateOf(emptyList<Station>())
        private set
    var position by mutableStateOf<Fix?>(null)
        private set

    /** Goes up each time the map should move to the position. */
    var centerRequest by mutableIntStateOf(0)
        private set

    /** The kind of station the user asked for. Null while the list is closed. */
    var openList by mutableStateOf<StationType?>(null)

    private var locating by mutableStateOf(false)
    private var mayLocate by mutableStateOf(false)
    private var locateJob: Job? = null

    val nearby by derivedStateOf {
        val here = position
        val type = openList
        when {
            !mayLocate -> NearbyState.NoPermission
            type != null && here != null && stations.isNotEmpty() ->
                NearbyState.Found(stations.nearby(type, here.latitude, here.longitude))
            locating || stations.isEmpty() -> NearbyState.Searching
            else -> NearbyState.NoLocation
        }
    }

    init {
        viewModelScope.launch { stations = app.stationStore.load().stations }
    }

    fun refresh() {
        viewModelScope.launch {
            profile = try {
                app.profileStore.load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Home then asks for contacts, and Profile shows that the data is damaged.
                Log.w("HomeViewModel", "Could not read the profile", e)
                null
            } ?: Profile()
        }
        locate()
    }

    fun locate(center: Boolean = false) {
        mayLocate = app.hasPermission(ACCESS_COARSE_LOCATION)
        if (!mayLocate) position = null
        if (center) centerRequest++
        if (!mayLocate || locateJob?.isActive == true) return
        locateJob = viewModelScope.launch {
            locating = true
            try {
                app.locator.locate(LOCATE_TIMEOUT_MILLIS)?.let { position = it }
            } catch (e: SecurityException) {
                // The user can take the permission away at any moment.
                Log.w("HomeViewModel", "Could not get the location", e)
            } finally {
                locating = false
            }
        }
    }

    /** Android does not say whether the call was made, only that the dialer opened. */
    fun logCall(type: StationType, name: String) {
        val event = HistoryEvent(
            type = when (type) {
                StationType.Police -> EventType.Police
                StationType.Fire -> EventType.Fire
                StationType.Hospital -> EventType.Medical
            },
            timeMillis = System.currentTimeMillis(),
            active = false,
            place = position?.coordinates,
            details = app.text(R.string.history_dialer, name)
        )
        viewModelScope.launch {
            try {
                app.historyDao.add(event)
            } catch (e: android.database.SQLException) {
                Log.w("HomeViewModel", "Could not write history", e)
            }
        }
    }
}
