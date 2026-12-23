package com.example.abhoy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Stored by name, so do not rename these. */
enum class EventType { Medical, Fire, Police, Panic, Tracking }

enum class EventOrder { All, Date, Time, Event }

@Entity(tableName = "events")
data class HistoryEvent(
    val type: EventType,
    val timeMillis: Long,
    val active: Boolean,
    /** Null when the location was not known. */
    val place: String?,
    val details: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

/** All and Time show newest first, Date is chronological, Event groups by type. */
fun List<HistoryEvent>.ordered(order: EventOrder): List<HistoryEvent> = when (order) {
    EventOrder.All, EventOrder.Time -> sortedByDescending { it.timeMillis }
    EventOrder.Date -> sortedBy { it.timeMillis }
    EventOrder.Event -> sortedWith(compareBy<HistoryEvent> { it.type }.thenByDescending { it.timeMillis })
}
