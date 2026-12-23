package com.example.abhoy

import com.example.abhoy.emergency.Fix
import com.example.abhoy.emergency.TRACK_DURATION_MILLIS
import com.example.abhoy.emergency.TRACK_INTERVAL_MILLIS
import com.example.abhoy.emergency.TRACK_MESSAGES_PER_CONTACT
import com.example.abhoy.emergency.repeatUpdates
import com.example.abhoy.emergency.trackMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrackingTest {
    @Test
    fun sendsEveryFiveMinutesAndStopsAfterAnHour() = runTest {
        val minutes = mutableListOf<Long>()
        repeatUpdates(TRACK_INTERVAL_MILLIS, TRACK_DURATION_MILLIS, { currentTime }) { first ->
            assertEquals(minutes.isEmpty(), first)
            minutes += currentTime / 60_000
            delay(40_000) // Finding a position and sending take time.
        }
        assertEquals((0L..55L step 5).toList(), minutes)
        assertEquals(60L, currentTime / 60_000)
        assertEquals(TRACK_MESSAGES_PER_CONTACT, minutes.size + 1)
    }

    @Test
    fun skipsMissedUpdatesInsteadOfSendingThemTogether() = runTest {
        val minutes = mutableListOf<Long>()
        repeatUpdates(TRACK_INTERVAL_MILLIS, TRACK_DURATION_MILLIS, { currentTime }) { first ->
            minutes += currentTime / 60_000
            if (first) delay(12 * 60_000)
        }
        assertEquals(listOf(0L, 15L, 20L), minutes.take(3))
    }

    @Test
    fun messagesFitOneSms() {
        val fix = Fix(23.7806, 90.4193, 0)
        assertTrue(trackMessage("x".repeat(99), fix, 100 * 60_000, true).length <= 160)
        assertEquals("Rina is here: https://maps.google.com/?q=23.78060,90.41930", trackMessage("Rina", fix, 0, false))
    }
}
