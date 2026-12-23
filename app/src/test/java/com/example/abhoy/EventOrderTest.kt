package com.example.abhoy

import com.example.abhoy.data.EventOrder
import com.example.abhoy.data.EventType
import com.example.abhoy.data.HistoryEvent
import com.example.abhoy.data.ordered
import org.junit.Assert.assertEquals
import org.junit.Test

class EventOrderTest {
    private fun event(type: EventType, time: Long) = HistoryEvent(type, time, false, null, "")

    private val events = listOf(
        event(EventType.Panic, 2),
        event(EventType.Medical, 1),
        event(EventType.Fire, 4),
        event(EventType.Medical, 3),
    )

    private fun times(order: EventOrder) = events.ordered(order).map { it.timeMillis }

    @Test
    fun allAndTimeShowNewestFirst() {
        assertEquals(listOf(4L, 3L, 2L, 1L), times(EventOrder.All))
        assertEquals(listOf(4L, 3L, 2L, 1L), times(EventOrder.Time))
    }

    @Test
    fun dateIsChronological() {
        assertEquals(listOf(1L, 2L, 3L, 4L), times(EventOrder.Date))
    }

    @Test
    fun eventGroupsByTypeThenNewest() {
        assertEquals(listOf(3L, 1L, 4L, 2L), times(EventOrder.Event))
    }
}
