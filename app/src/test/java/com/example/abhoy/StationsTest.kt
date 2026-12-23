package com.example.abhoy

import com.example.abhoy.data.Station
import com.example.abhoy.data.StationList
import com.example.abhoy.data.StationType
import com.example.abhoy.data.distanceKm
import com.example.abhoy.data.nearby
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StationsTest {
    // One degree of latitude is about 111 km.
    private fun station(km: Double, phone: String? = null, type: StationType = StationType.Police) =
        Station(type, 23.0 + km / 111.195, 90.0, name = "$km", phone = phone)

    private fun names(vararg stations: Station) =
        stations.toList().shuffled().nearby(StationType.Police, 23.0, 90.0).map { it.station.name }

    @Test
    fun distanceIsRight() {
        // Dhaka to Chattogram is about 214 km in a straight line.
        assertEquals(214.0, distanceKm(23.8103, 90.4125, 22.3569, 91.7832), 4.0)
    }

    @Test
    fun sortsByDistanceAndKeepsTheType() {
        assertEquals(
            listOf("1.0", "2.0", "5.0"),
            names(station(5.0), station(1.0), station(2.0), station(0.5, type = StationType.Fire))
        )
    }

    @Test
    fun addsTheNearestStationThatHasANumber() {
        val near = (1..10).map { station(it.toDouble()) }.toTypedArray()
        assertEquals("20.0", names(*near, station(20.0, "+8801712345678")).last())
    }

    @Test
    fun farNumbersAndFarStationsAreLeftOut() {
        val near = (1..10).map { station(it.toDouble()) }.toTypedArray()
        assertEquals("8.0", names(*near, station(60.0, "+8801712345678")).last())
        assertTrue(names(station(150.0, "+8801712345678")).isEmpty())
    }

    @Test
    fun bundledListIsComplete() {
        val stations = Json.decodeFromString<StationList>(File("src/main/assets/stations.json").readText()).stations
        StationType.entries.forEach { type -> assertTrue("$type", stations.count { it.type == type } > 100) }
        assertTrue(stations.all { it.lat in 20.5..26.7 && it.lon in 88.0..92.7 })
        assertTrue(stations.mapNotNull { it.phone }.all { Regex("""\+880\d{8,10}""").matches(it) })
    }
}
