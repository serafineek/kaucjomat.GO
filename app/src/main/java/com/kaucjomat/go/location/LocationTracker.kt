package com.kaucjomat.go.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

/**
 * Współrzędne geograficzne użytkownika na mapie.
 */
data class UserLocation(
    val latitude: Double,
    val longitude: Double,
)

/**
 * Domyślna lokalizacja startowa (centrum Rzeszowa, przed pobraniem lokalizacji GPS).
 */
val DEFAULT_USER_LOCATION = UserLocation(
    latitude = 50.0412,
    longitude = 21.9991,
)

val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/**
 * Sprawdza, czy aplikacja posiada przynajmniej przybliżone uprawnienie do lokalizacji.
 */
fun hasLocationPermission(context: Context): Boolean =
    LOCATION_PERMISSIONS.any { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

/**
 * Pobiera bieżącą (lub najnowszą znaną) lokalizację GPS użytkownika przez FusedLocationProviderClient.
 */
class LocationTracker(private val context: Context) {
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        onLocationResult: (UserLocation) -> Unit,
        onError: () -> Unit = {},
    ) {
        if (!hasLocationPermission(context)) {
            onError()
            return
        }

        val tokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onLocationResult(UserLocation(location.latitude, location.longitude))
                } else {
                    fetchLastKnownOrSingleUpdate(onLocationResult, onError)
                }
            }
            .addOnFailureListener {
                fetchLastKnownOrSingleUpdate(onLocationResult, onError)
            }
    }

    @SuppressLint("MissingPermission")
    private fun fetchLastKnownOrSingleUpdate(
        onLocationResult: (UserLocation) -> Unit,
        onError: () -> Unit,
    ) {
        if (!hasLocationPermission(context)) {
            onError()
            return
        }

        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    onLocationResult(UserLocation(location.latitude, location.longitude))
                } else {
                    requestSingleLocationUpdate(onLocationResult, onError)
                }
            }
            .addOnFailureListener {
                requestSingleLocationUpdate(onLocationResult, onError)
            }
    }

    @SuppressLint("MissingPermission")
    private fun requestSingleLocationUpdate(
        onLocationResult: (UserLocation) -> Unit,
        onError: () -> Unit,
    ) {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMaxUpdates(1)
            .setDurationMillis(8_000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                fusedClient.removeLocationUpdates(this)
                val loc = result.lastLocation
                if (loc != null) {
                    onLocationResult(UserLocation(loc.latitude, loc.longitude))
                } else {
                    onError()
                }
            }
        }

        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }.onFailure {
            onError()
        }
    }
}
