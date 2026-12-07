package com.kaucjomat.go.data.remote

import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.domain.model.ActiveNavigationRoute
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.RoutePoint
import com.kaucjomat.go.domain.model.TravelMode
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

private const val ROUTE_CACHE_TTL_MS = 10L * 60L * 1000L
private const val ROUTE_CACHE_MAX_ENTRIES = 80

private data class CachedRouteEntry(
    val route: ActiveNavigationRoute,
    val cachedAtMs: Long,
)

/**
 * Wyznacza trasę pieszą lub samochodową z darmowego API OSRM (OpenStreetMap)
 * z pamięcią podręczną (chroniącą darmowy limit zapytań) oraz fallbackiem offline.
 */
object OsrmRouteRepository {

    private val routeCache = ConcurrentHashMap<String, CachedRouteEntry>()

    suspend fun fetchRoute(
        origin: UserLocation,
        destination: Machine,
        mode: TravelMode,
    ): ActiveNavigationRoute {
        val cacheKey = "${(origin.latitude * 2000).roundToInt()}|${(origin.longitude * 2000).roundToInt()}|${destination.id}|${mode.name}"
        val now = System.currentTimeMillis()
        routeCache[cacheKey]?.let { cached ->
            if ((now - cached.cachedAtMs) < ROUTE_CACHE_TTL_MS) {
                return cached.route
            }
            routeCache.remove(cacheKey)
        }

        val resolved = withContext(Dispatchers.IO) {
            val url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                mode.osrmProfile,
                origin.longitude,
                origin.latitude,
                destination.longitude,
                destination.latitude,
            )

            val remote = runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    setRequestProperty("User-Agent", "KaucjomatGO-Android/1.0")
                }
                try {
                    if (connection.responseCode !in 200..299) {
                        null
                    } else {
                        val body = connection.inputStream.bufferedReader().use { it.readText() }
                        parseOsrmRouteJson(body, destination, mode)
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()

            remote ?: buildFallbackRoute(origin, destination, mode)
        }

        if (!resolved.isFallbackLine) {
            if (routeCache.size >= ROUTE_CACHE_MAX_ENTRIES) {
                routeCache.clear()
            }
            routeCache[cacheKey] = CachedRouteEntry(resolved, System.currentTimeMillis())
        }
        return resolved
    }

    internal fun parseOsrmRouteJson(
        rawJson: String,
        destination: Machine,
        mode: TravelMode,
    ): ActiveNavigationRoute? = runCatching {
        val root = Json.parseToJsonElement(rawJson).jsonObject
        if (root["code"]?.jsonPrimitive?.content != "Ok") return null
        val route = root["routes"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null

        val distanceMeters = route["distance"]?.jsonPrimitive?.doubleOrNull?.roundToInt() ?: return null
        val durationSeconds = route["duration"]?.jsonPrimitive?.doubleOrNull ?: return null
        val coordinates = route["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: return null

        val points = coordinates.mapNotNull { entry ->
            val pair = entry.jsonArray
            val lng = pair.getOrNull(0)?.jsonPrimitive?.doubleOrNull
            val lat = pair.getOrNull(1)?.jsonPrimitive?.doubleOrNull
            if (lat != null && lng != null) RoutePoint(lat, lng) else null
        }
        if (points.size < 2) return null

        ActiveNavigationRoute(
            targetMachine = destination,
            travelMode = mode,
            points = points,
            distanceMeters = max(1, distanceMeters),
            durationMinutes = max(1, (durationSeconds / 60.0).roundToInt()),
            isFallbackLine = false,
        )
    }.getOrNull()

    fun buildFallbackRoute(
        origin: UserLocation,
        destination: Machine,
        mode: TravelMode,
    ): ActiveNavigationRoute {
        val distanceMeters = distanceMetersBetween(
            origin.latitude,
            origin.longitude,
            destination.latitude,
            destination.longitude,
        ).coerceAtLeast(1)
        val metersPerMinute = when (mode) {
            TravelMode.WALK -> 78.0
            TravelMode.DRIVE -> 480.0
        }
        return ActiveNavigationRoute(
            targetMachine = destination,
            travelMode = mode,
            points = listOf(
                RoutePoint(origin.latitude, origin.longitude),
                RoutePoint(destination.latitude, destination.longitude),
            ),
            distanceMeters = distanceMeters,
            durationMinutes = max(1, (distanceMeters / metersPerMinute).roundToInt()),
            isFallbackLine = true,
        )
    }
}
