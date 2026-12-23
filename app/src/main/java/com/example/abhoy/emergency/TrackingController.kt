package com.example.abhoy.emergency

import android.util.Log
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.data.EventType
import com.example.abhoy.data.HistoryEvent
import com.example.abhoy.data.Profile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val TRACK_INTERVAL_MILLIS = 5 * 60_000L
const val TRACK_DURATION_MILLIS = 60 * 60_000L

/** Updates plus the closing message. */
const val TRACK_MESSAGES_PER_CONTACT = (TRACK_DURATION_MILLIS / TRACK_INTERVAL_MILLIS).toInt() + 1

private const val LOCATE_TIMEOUT_MILLIS = 30_000L

data class Tracking(
    val endsAtMillis: Long,
    /** When an update last reached every contact's network. Null before the first one. */
    val lastSentMillis: Long? = null,
    /** True if the latest update failed for at least one contact. */
    val failed: Boolean = false,
)

/** Calls [update] at once and then every [interval], and returns when [duration] is over. */
suspend fun repeatUpdates(interval: Long, duration: Long, now: () -> Long, update: suspend (first: Boolean) -> Unit) {
    val start = now()
    var next = 0L
    while (next < duration) {
        update(next == 0L)
        // Measured from the start, so slow updates do not push the later ones back.
        next += interval
        while (start + next <= now()) next += interval
        delay(start + minOf(next, duration) - now())
    }
}

/** Texts the position to the contacts for an hour. TrackingService keeps the phone awake for it. */
class TrackingController(private val app: AbhoyApplication) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val state = MutableStateFlow<Tracking?>(null)
    private var job: Job? = null
    private var finish: () -> Unit = {}

    val tracking: StateFlow<Tracking?> = state.asStateFlow()

    init {
        scope.launch { saveHistory { app.historyDao.resolveTracking() } }
    }

    fun start(profile: Profile) {
        val recipients = profile.recipients()
        if (state.value != null || recipients.isEmpty()) return
        state.value = Tracking(System.currentTimeMillis() + TRACK_DURATION_MILLIS)

        var eventId: Long? = null
        finish = {
            state.value = null
            scope.launch {
                eventId?.let { id -> saveHistory { app.historyDao.resolve(id) } }
                sendToAll(recipients, trackEndMessage(profile.fullName))
            }
        }
        job = scope.launch {
            repeatUpdates(TRACK_INTERVAL_MILLIS, TRACK_DURATION_MILLIS, System::currentTimeMillis) { first ->
                val fix = locate()
                if (first) eventId = logStart(recipients.size, fix)
                val now = System.currentTimeMillis()
                val sent = sendToAll(recipients, trackMessage(profile.fullName, fix, now, first))
                state.update { it?.copy(lastSentMillis = if (sent) now else it.lastSentMillis, failed = !sent) }
            }
            finish()
        }
        TrackingService.start(app)
    }

    /** Also tells the contacts, so that silence does not worry them. */
    fun stop() {
        if (state.value == null) return
        job?.cancel()
        finish()
    }

    private suspend fun sendToAll(recipients: List<Recipient>, text: String): Boolean = coroutineScope {
        recipients.map { async { app.smsSender.send(it.phone, text) } }.awaitAll().all { it }
    }

    private suspend fun locate(): Fix? = try {
        app.locator.locate(LOCATE_TIMEOUT_MILLIS)
    } catch (e: SecurityException) {
        Log.w("TrackingController", "Could not get the location", e)
        null
    }

    private suspend fun logStart(count: Int, fix: Fix?): Long? {
        var id: Long? = null
        saveHistory {
            id = app.historyDao.add(
                HistoryEvent(
                    EventType.Tracking,
                    System.currentTimeMillis(),
                    true,
                    fix?.coordinates,
                    app.text(R.string.history_tracking, count)
                )
            )
        }
        return id
    }

    private suspend fun saveHistory(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: android.database.SQLException) {
            Log.w("TrackingController", "Could not write history", e)
        }
    }
}
