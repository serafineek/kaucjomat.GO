package com.kaucjomat.go.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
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
 * Domyślna lokalizacja startowa (centrum Rzeszowa, zgodnie z punktami w makiecie).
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
 * Pobiera bieżącą (lub ostatnią znaną) lokalizację GPS przez FusedLocationProviderClient.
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
        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onLocationResult(UserLocation(location.latitude, location.longitude))
                } else {
                    fetchLastKnownLocation(onLocationResult, onError)
                }
            }
            .addOnFailureListener {
                fetchLastKnownLocation(onLocationResult, onError)
            }
    }

    @SuppressLint("MissingPermission")
    private fun fetchLastKnownLocation(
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
                    onError()
                }
            }
            .addOnFailureListener { onError() }
    }
}
