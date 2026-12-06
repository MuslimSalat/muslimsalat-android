package com.muslimsalat.app.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Approximate location, read only while the app is open. There is no background
 * location: a traveller's new place is noticed the next time the app is used.
 */
object DeviceLocation {
    const val PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

    fun allowed(context: Context) =
        ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED

    private fun providers(manager: LocationManager): List<String> {
        val wanted = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            // Before Android 12 the satellite provider needs precise location.
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.GPS_PROVIDER)
        }
        return wanted.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    }

    @SuppressLint("MissingPermission")
    suspend fun current(context: Context): Location? {
        if (!allowed(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val known = manager.allProviders
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.elapsedRealtimeNanos }
        if (known != null && SystemClock.elapsedRealtimeNanos() - known.elapsedRealtimeNanos < FRESH_NANOS) return known
        for (provider in providers(manager)) {
            val fresh = withTimeoutOrNull(WAIT_MS) {
                suspendCancellableCoroutine<Location?> { continuation ->
                    val cancel = CancellationSignal()
                    continuation.invokeOnCancellation { cancel.cancel() }
                    try {
                        LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context)) {
                            if (continuation.isActive) continuation.resume(it)
                        }
                    } catch (_: SecurityException) {
                        continuation.resume(null)
                    } catch (_: IllegalArgumentException) {
                        continuation.resume(null)
                    }
                }
            }
            if (fresh != null) return fresh
        }
        return known
    }

    private const val FRESH_NANOS = 5 * 60 * 1_000_000_000L
    private const val WAIT_MS = 12_000L
}
