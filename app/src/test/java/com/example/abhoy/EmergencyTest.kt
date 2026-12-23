package com.example.abhoy

import com.example.abhoy.data.Contact
import com.example.abhoy.data.Profile
import com.example.abhoy.emergency.Fix
import com.example.abhoy.emergency.recipients
import com.example.abhoy.emergency.safeMessage
import com.example.abhoy.emergency.sosMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class EmergencyTest {
    private val now = 1_000_000_000L
    private fun fixAged(minutes: Long) = Fix(23.7806, 90.4193, now - minutes * 60_000)

    @Test
    fun sosHasNameAndMapLink() {
        assertEquals(
            "SOS! Rina needs help. https://maps.google.com/?q=23.78060,90.41930",
            sosMessage(" Rina ", fixAged(0), now)
        )
    }

    @Test
    fun oldAndMissingLocationsAreSaid() {
        assertTrue(sosMessage("", fixAged(30), now).endsWith("(location is 30 min old)"))
        assertTrue(sosMessage("", fixAged(300), now).endsWith("(location is 5 hours old)"))
        assertEquals("SOS! I need help. Location not available.", sosMessage("", null, now))
    }

    @Test
    fun longNameStillFitsOneSms() {
        assertTrue(sosMessage("x".repeat(200), fixAged(100), now).length <= 160)
        assertTrue(safeMessage("x".repeat(200)).length <= 160)
    }

    @Test
    fun linkIgnoresPhoneLanguage() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("bn-BD"))
            assertTrue("q=23.78060,90.41930" in sosMessage("", fixAged(0), now))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun recipientsSkipEmptyAndRepeatedNumbers() {
        val profile = Profile(
            contacts = listOf(Contact("A", "01712345678"), Contact("B", "+8801712345678"), Contact())
        )
        assertEquals(listOf("A"), profile.recipients().map { it.name })
    }
}
