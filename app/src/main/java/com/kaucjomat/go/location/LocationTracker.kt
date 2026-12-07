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
 * Domyślna lokalizacja używana przez testy jednostkowe i podglądy UI.
 */
val DEFAULT_USER_LOCATION = UserLocation(
    latitude = 50.0412,
    longitude = 21.9991,
)

/**
 * Geograficzny środek Polski (używany przed pierwszym odczytem GPS lub zapisaną pozycją).
 */
val POLAND_CENTER_LOCATION = UserLocation(
    latitude = 52.0693,
    longitude = 19.4803,
)

private const val LOCATION_PREFS_NAME = "kaucjomat_last_location"
private const val KEY_LAST_LAT = "last_lat"
private const val KEY_LAST_LNG = "last_lng"

/**
 * Zapisuje i odczytuje ostatnią znaną pozycję GPS użytkownika między uruchomieniami aplikacji.
 */
object LastLocationStore {
    fun loadSavedLocation(context: Context): UserLocation? {
        val prefs = context.applicationContext.getSharedPreferences(LOCATION_PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LAST_LAT) || !prefs.contains(KEY_LAST_LNG)) return null
        val lat = Double.fromBits(prefs.getLong(KEY_LAST_LAT, 0L))
        val lng = Double.fromBits(prefs.getLong(KEY_LAST_LNG, 0L))
        return if (lat in -90.0..90.0 && lng in -180.0..180.0) {
            UserLocation(lat, lng)
        } else {
            null
        }
    }

    fun saveLocation(context: Context, location: UserLocation) {
        context.applicationContext.getSharedPreferences(LOCATION_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_LAT, location.latitude.toBits())
            .putLong(KEY_LAST_LNG, location.longitude.toBits())
            .apply()
    }
}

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
