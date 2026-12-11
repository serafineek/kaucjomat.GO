package com.kaucjomat.go.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.concurrent.atomic.AtomicBoolean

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
private const val MAX_CURRENT_FIX_AGE_MS = 15_000L
private const val MAX_FALLBACK_CACHE_AGE_MS = 15L * 60L * 1000L // 15 min
private const val MAX_ACCEPTABLE_ACCURACY_METERS = 1_500f

/**
 * Zapisuje i odczytuje ostatnią znaną pozycję GPS użytkownika między uruchomieniami aplikacji.
 */
object LastLocationStore {
    fun loadSavedLocation(context: Context): UserLocation? {
        val prefs = context.applicationContext.getSharedPreferences(LOCATION_PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LAST_LAT) || !prefs.contains(KEY_LAST_LNG)) return null
        val lat = Double.fromBits(prefs.getLong(KEY_LAST_LAT, 0L))
        val lng = Double.fromBits(prefs.getLong(KEY_LAST_LNG, 0L))
        return if (lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0) {
            UserLocation(lat, lng)
        } else {
            null
        }
    }

    fun saveLocation(context: Context, location: UserLocation) {
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return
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

fun hasPreciseLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

/**
 * Pobiera świeżą, wiarygodną lokalizację GPS/Wi-Fi przez FusedLocationProviderClient:
 * 1. Najpierw wymusza świeży odczyt `CurrentLocationRequest` (maks. 15 s wieku, odrzuca niecelne > 1,5 km),
 * 2. Jeśli telefon jest w budynku bez fixa satelitarnego, prosi o żywą aktualizację (GPS + Wi-Fi),
 * 3. Dopiero w ostateczności sięga po `lastLocation`, i tylko jeśli ma < 15 min oraz dokładność <= 1,5 km.
 */
class LocationTracker(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(appContext)
    }

    private var activeTokenSource: CancellationTokenSource? = null
    private var activeCallback: LocationCallback? = null
    private var activeTimeoutRunnable: Runnable? = null

    fun cancel() {
        activeTokenSource?.cancel()
        activeTokenSource = null
        activeCallback?.let { callback ->
            runCatching { fusedClient.removeLocationUpdates(callback) }
        }
        activeCallback = null
        activeTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        activeTimeoutRunnable = null
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        onLocationResult: (UserLocation) -> Unit,
        onError: () -> Unit = {},
    ) {
        cancel()
        if (!hasLocationPermission(appContext)) {
            onError()
            return
        }

        val tokenSource = CancellationTokenSource()
        activeTokenSource = tokenSource

        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
            .setMaxUpdateAgeMillis(MAX_CURRENT_FIX_AGE_MS)
            .setDurationMillis(7_000L)
            .build()

        fusedClient.getCurrentLocation(request, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null && isReasonablyAccurate(location)) {
                    onLocationResult(UserLocation(location.latitude, location.longitude))
                } else {
                    requestFreshLocationUpdate(onLocationResult, onError)
                }
            }
            .addOnFailureListener {
                requestFreshLocationUpdate(onLocationResult, onError)
            }
    }

    @SuppressLint("MissingPermission")
    private fun requestFreshLocationUpdate(
        onLocationResult: (UserLocation) -> Unit,
        onError: () -> Unit,
    ) {
        if (!hasLocationPermission(appContext)) {
            onError()
            return
        }

        val finished = AtomicBoolean(false)
        val priority = if (hasPreciseLocationPermission(appContext)) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        val request = LocationRequest.Builder(priority, 1_000L)
            .setMinUpdateIntervalMillis(500L)
            .setMaxUpdates(2)
            .setDurationMillis(7_000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val best = result.locations
                    .filter { isReasonablyAccurate(it) }
                    .minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
                    ?: result.lastLocation?.takeIf { isReasonablyAccurate(it) }
                    ?: return
                if (!finished.compareAndSet(false, true)) return
                cancel()
                onLocationResult(UserLocation(best.latitude, best.longitude))
            }
        }

        val timeoutRunnable = Runnable {
            if (!finished.compareAndSet(false, true)) return@Runnable
            cancel()
            fallbackToRecentLastLocation(onLocationResult, onError)
        }

        activeCallback = callback
        activeTimeoutRunnable = timeoutRunnable
        mainHandler.postDelayed(timeoutRunnable, 7_200L)

        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }.onFailure {
            if (finished.compareAndSet(false, true)) {
                cancel()
                fallbackToRecentLastLocation(onLocationResult, onError)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fallbackToRecentLastLocation(
        onLocationResult: (UserLocation) -> Unit,
        onError: () -> Unit,
    ) {
        if (!hasLocationPermission(appContext)) {
            onError()
            return
        }

        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null && isRecentAndAccurate(location)) {
                    onLocationResult(UserLocation(location.latitude, location.longitude))
                } else {
                    onError()
                }
            }
            .addOnFailureListener {
                onError()
            }
    }

    private fun isReasonablyAccurate(location: Location): Boolean {
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return false
        if (location.latitude == 0.0 && location.longitude == 0.0) return false
        if (location.hasAccuracy() && location.accuracy > MAX_ACCEPTABLE_ACCURACY_METERS) return false
        return true
    }

    private fun isRecentAndAccurate(location: Location): Boolean {
        if (!isReasonablyAccurate(location)) return false
        val ageMs = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
        return ageMs in 0L..MAX_FALLBACK_CACHE_AGE_MS
    }
}
