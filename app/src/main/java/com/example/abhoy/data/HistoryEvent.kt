package com.example.abhoy.data

import androidx.annotation.StringRes
import com.example.abhoy.R
import java.util.Calendar

enum class EventType { Medical, Fire, Police, Panic }

enum class EventOrder { All, Date, Time, Event }

data class HistoryEvent(
    val type: EventType,
    val timeMillis: Long,
    val active: Boolean,
    @StringRes val place: Int,
    @StringRes val details: Int,
)

/** All and Time show newest first, Date is chronological, Event groups by type. */
fun List<HistoryEvent>.ordered(order: EventOrder): List<HistoryEvent> = when (order) {
    EventOrder.All, EventOrder.Time -> sortedByDescending { it.timeMillis }
    EventOrder.Date -> sortedBy { it.timeMillis }
    EventOrder.Event -> sortedWith(compareBy<HistoryEvent> { it.type }.thenByDescending { it.timeMillis })
}

/** Placeholder until events are stored on the device. */
val sampleEvents = listOf(
    HistoryEvent(EventType.Medical, sampleTime(15, 20, 30), true, R.string.sample_place_1, R.string.sample_detail_medical),
    HistoryEvent(EventType.Fire, sampleTime(12, 10, 15), false, R.string.sample_place_2, R.string.sample_detail_fire),
    HistoryEvent(EventType.Police, sampleTime(10, 14, 45), false, R.string.sample_place_3, R.string.sample_detail_police),
    HistoryEvent(EventType.Panic, sampleTime(8, 11, 20), false, R.string.sample_place_4, R.string.sample_detail_panic),
)

private fun sampleTime(day: Int, hour: Int, minute: Int): Long =
    Calendar.getInstance().apply {
        clear()
        set(2024, Calendar.MARCH, day, hour, minute)
    }.timeInMillis
