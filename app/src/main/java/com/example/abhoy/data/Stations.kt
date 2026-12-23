package com.example.abhoy.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class StationType { Police, Fire, Hospital }

/** From OpenStreetMap. Names and phone numbers are often missing, and nobody has verified them. */
@Serializable
data class Station(
    val type: StationType,
    val lat: Double,
    val lon: Double,
    val name: String? = null,
    val nameBn: String? = null,
    val phone: String? = null,
)

@Serializable
class StationList(val date: String, val stations: List<Station>)

class NearbyStation(val station: Station, val distanceKm: Double)

private const val NEAREST_COUNT = 8
private const val CALLABLE_COUNT = 3

// A station further away than this cannot help, so its number is not offered.
private const val CALLABLE_KM = 30.0
private const val LISTED_KM = 100.0

/**
 * The nearest stations, plus the nearest few that have a phone number.
 * Few stations have one, so without the second group there is often nobody to call.
 */
fun List<Station>.nearby(type: StationType, lat: Double, lon: Double): List<NearbyStation> {
    val sorted = filter { it.type == type }
        .map { NearbyStation(it, distanceKm(lat, lon, it.lat, it.lon)) }
        .filter { it.distanceKm <= LISTED_KM }
        .sortedBy { it.distanceKm }
    val callable = sorted.filter { it.station.phone != null && it.distanceKm <= CALLABLE_KM }
    return (sorted.take(NEAREST_COUNT) + callable.take(CALLABLE_COUNT)).distinct().sortedBy { it.distanceKm }
}

fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * 6371.0 * asin(sqrt(h))
}

/** Reads the list that ships inside the app, so it works without internet. */
class StationStore(private val context: Context) {
    private val lock = Mutex()
    private var cached: StationList? = null

    suspend fun load(): StationList = lock.withLock {
        cached ?: withContext(Dispatchers.IO) {
            val text = context.assets.open("stations.json").bufferedReader().use { it.readText() }
            Json.decodeFromString<StationList>(text)
        }.also { cached = it }
    }
}
