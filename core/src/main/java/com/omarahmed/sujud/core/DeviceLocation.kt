package com.omarahmed.sujud.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class DeviceLocation(context: Context) {
    private val context = context.applicationContext
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this.context) }
    private val manager by lazy { this.context.getSystemService<LocationManager>() }

    val hasPermission: Boolean
        get() = PERMISSIONS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission")
    fun lastKnown(): Coordinates? {
        if (!hasPermission) return null
        val manager = manager ?: return null
        return manager.getProviders(true)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.toCoordinates()
    }

    suspend fun current(): Coordinates? {
        if (!hasPermission) return null
        return withTimeoutOrNull(TIMEOUT_MS) {
            (if (hasPlayServices) withTimeoutOrNull(FUSED_DURATION_MS + 2_000) { fusedCurrent() } else null)
                ?: platformCurrent()
        }
    }

    private val hasPlayServices: Boolean
        get() = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    @SuppressLint("MissingPermission")
    private suspend fun fusedCurrent(): Coordinates? {
        val source = CancellationTokenSource()
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_AGE_MS)
            .setDurationMillis(FUSED_DURATION_MS)
            .build()
        return try {
            fused.getCurrentLocation(request, source.token).await()?.toCoordinates()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            source.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun platformCurrent(): Coordinates? {
        val manager = manager ?: return null
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        val enabled = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
        for (provider in candidates.filter { it in enabled }) {
            withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { platformCurrent(manager, provider) }?.let { return it }
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun platformCurrent(manager: LocationManager, provider: String): Coordinates? =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            try {
                LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) {
                    if (continuation.isActive) continuation.resume(it?.toCoordinates())
                }
                continuation.invokeOnCancellation { signal.cancel() }
            } catch (_: RuntimeException) {
                continuation.resume(null)
            }
        }

    companion object {
        val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        private const val TIMEOUT_MS = 30_000L
        private const val FUSED_DURATION_MS = 15_000L
        private const val MAX_AGE_MS = 120_000L
        private const val PROVIDER_TIMEOUT_MS = 12_000L
    }
}

fun Location.toCoordinates() = Coordinates(latitude, longitude)
