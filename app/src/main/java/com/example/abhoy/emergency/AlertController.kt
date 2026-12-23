package com.example.abhoy.emergency

import android.util.Log
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.R
import com.example.abhoy.data.EventType
import com.example.abhoy.data.HistoryEvent
import com.example.abhoy.data.Profile
import com.example.abhoy.data.normalizePhone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

private const val COUNTDOWN_SECONDS = 5
private const val LOCATE_TIMEOUT_MILLIS = 15_000L

enum class AlertKind { Sos, Safe }

enum class SendStatus { Sending, Sent, Failed }

data class Recipient(val name: String, val phone: String, val status: SendStatus = SendStatus.Sending)

sealed interface AlertPhase {
    data class Countdown(val seconds: Int) : AlertPhase
    data object Locating : AlertPhase
    data object Sending : AlertPhase
    data object Finished : AlertPhase

    /** The app may not send SMS itself, so the user must press Send in the SMS app. */
    data object NeedsSmsApp : AlertPhase
}

data class Alert(
    val kind: AlertKind,
    val phase: AlertPhase,
    val recipients: List<Recipient>,
    val text: String = "",
) {
    val running get() = phase != AlertPhase.Finished && phase != AlertPhase.NeedsSmsApp
}

/** Contacts that can receive an alert, without repeated numbers. */
fun Profile.recipients(): List<Recipient> = contacts
    .mapNotNull { contact -> normalizePhone(contact.phone)?.let { Recipient(contact.name.trim(), it) } }
    .distinctBy { it.phone }

/** Runs one alert at a time. It belongs to the application, so closing a screen does not stop it. */
class AlertController(private val app: AbhoyApplication) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val state = MutableStateFlow<Alert?>(null)
    private var job: Job? = null
    private var event: HistoryEvent? = null

    val alert: StateFlow<Alert?> = state.asStateFlow()

    fun startSos(profile: Profile) = start(AlertKind.Sos, AlertPhase.Countdown(COUNTDOWN_SECONDS), profile) {
        // Look for the position during the countdown, so it is often ready when the countdown ends.
        val position = scope.async { locate() }
        try {
            for (second in COUNTDOWN_SECONDS downTo 1) {
                setPhase(AlertPhase.Countdown(second))
                delay(1000)
            }
            setPhase(AlertPhase.Locating)
            val fix = position.await()
            val now = System.currentTimeMillis()
            state.update { it?.copy(text = sosMessage(profile.fullName, fix, now)) }
            logSos(now, fix)
            deliver()
        } finally {
            position.cancel()
        }
    }

    fun startSafe(profile: Profile) = start(AlertKind.Safe, AlertPhase.Sending, profile) {
        state.update { it?.copy(text = safeMessage(profile.fullName)) }
        saveHistory { app.historyDao.resolveAll() }
        deliver()
    }

    /** Only the countdown can be cancelled. After that, messages may already be on their way. */
    fun cancel() {
        if (state.value?.phase is AlertPhase.Countdown) {
            job?.cancel()
            state.value = null
        }
    }

    fun retry() {
        if (state.value?.running != false) return
        job = scope.launch { deliver() }
        EmergencyService.start(app)
    }

    fun close() {
        if (state.value?.running == false) state.value = null
    }

    private fun start(kind: AlertKind, phase: AlertPhase, profile: Profile, run: suspend () -> Unit) {
        if (state.value?.running == true) return
        event = null
        state.value = Alert(kind, phase, profile.recipients())
        job = scope.launch { run() }
        EmergencyService.start(app)
    }

    private suspend fun locate(): Fix? = try {
        app.locator.locate(LOCATE_TIMEOUT_MILLIS)
    } catch (e: RuntimeException) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        // An alert without a position is better than no alert.
        Log.w("AlertController", "Could not get the location", e)
        null
    }

    private suspend fun deliver() {
        val alert = state.value ?: return
        if (!app.canSendSms()) {
            updateLog(app.getString(R.string.history_sos_app))
            setPhase(AlertPhase.NeedsSmsApp)
            return
        }
        val pending = alert.recipients.filter { it.status != SendStatus.Sent }
        pending.forEach { setStatus(it.phone, SendStatus.Sending) }
        setPhase(AlertPhase.Sending)
        pending.map { recipient ->
            scope.launch {
                val sent = app.smsSender.send(recipient.phone, alert.text)
                setStatus(recipient.phone, if (sent) SendStatus.Sent else SendStatus.Failed)
            }
        }.joinAll()

        val results = state.value?.recipients.orEmpty()
        val sent = results.count { it.status == SendStatus.Sent }
        updateLog(app.getString(R.string.history_sos_result, sent, results.size))
        setPhase(AlertPhase.Finished)
    }

    private fun setPhase(phase: AlertPhase) = state.update { it?.copy(phase = phase) }

    private fun setStatus(phone: String, status: SendStatus) = state.update { alert ->
        alert?.copy(recipients = alert.recipients.map { if (it.phone == phone) it.copy(status = status) else it })
    }

    /** Written before sending, so there is a record even if the phone dies meanwhile. */
    private suspend fun logSos(now: Long, fix: Fix?) = saveHistory {
        val started = HistoryEvent(EventType.Panic, now, true, fix?.coordinates, app.getString(R.string.history_sos_started))
        event = started.copy(id = app.historyDao.add(started))
    }

    private suspend fun updateLog(details: String) = saveHistory {
        event?.let { app.historyDao.setDetails(it.id, details) }
    }

    /** A full disk or broken database must never stop an alert. */
    private suspend fun saveHistory(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: android.database.SQLException) {
            Log.w("AlertController", "Could not write history", e)
        }
    }
}
