package com.example.abhoy.emergency

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class Locator(private val context: Context) {
    private val manager = context.getSystemService(LocationManager::class.java)

    /**
     * Returns the first fresh position any provider finds, else the newest one the phone remembers.
     * Returns null without permission or if there is neither.
     */
    @SuppressLint("MissingPermission") // usableProviders() is empty without permission.
    suspend fun locate(timeoutMillis: Long): Fix? {
        val providers = usableProviders()
        val fresh = withTimeoutOrNull(timeoutMillis) {
            channelFlow {
                providers.filter(manager::isProviderEnabled).forEach { provider ->
                    launch { currentLocation(provider)?.let { send(it) } }
                }
            }.firstOrNull()
        }
        val location = fresh ?: providers.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.time }
        return location?.let { Fix(it.latitude, it.longitude, it.time) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(provider: String): Location? = suspendCancellableCoroutine { result ->
        val cancel = CancellationSignal()
        result.invokeOnCancellation { cancel.cancel() }
        LocationManagerCompat.getCurrentLocation(
            manager, provider, cancel, ContextCompat.getMainExecutor(context)
        ) { result.resume(it) }
    }

    private fun usableProviders(): List<String> {
        val fine = context.hasPermission(ACCESS_FINE_LOCATION)
        if (!fine && !context.hasPermission(ACCESS_COARSE_LOCATION)) return emptyList()
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            if (fine) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { it in manager.allProviders }
    }
}
