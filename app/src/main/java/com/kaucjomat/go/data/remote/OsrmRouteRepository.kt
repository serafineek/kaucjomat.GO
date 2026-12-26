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
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

private const val ROUTE_CACHE_TTL_MS = 10L * 60L * 1000L
private const val ROUTE_CACHE_MAX_ENTRIES = 80
private const val MAX_ROUTE_RESPONSE_BYTES = 2 * 1024 * 1024 // 2 MB limit (ochrona przed OOM)
private const val WALKING_METERS_PER_MINUTE = 78.0
private const val DRIVING_METERS_PER_MINUTE = 480.0
private const val MAX_PLAUSIBLE_WALK_SPEED_MPS = 2.2

private data class CachedRouteEntry(
    val route: ActiveNavigationRoute,
    val cachedAtMs: Long,
)

internal data class RouteEndpointCandidate(
    val url: String,
    val isCarOnlyFallback: Boolean,
)

/**
 * Wyznacza trasę pieszą lub samochodową z darmowego API OSRM / OpenStreetMap FOSSGIS
 * (oddzielne profile pieszy i samochodowy) z pamięcią podręczną oraz fallbackiem offline.
 */
object OsrmRouteRepository {

    private val routeCache = ConcurrentHashMap<String, CachedRouteEntry>()

    internal fun buildEndpointCandidates(
        origin: UserLocation,
        destination: Machine,
        mode: TravelMode,
    ): List<RouteEndpointCandidate> {
        val primaryUrl = when (mode) {
            TravelMode.WALK -> String.format(
                Locale.US,
                "https://routing.openstreetmap.de/routed-foot/route/v1/foot/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                origin.longitude,
                origin.latitude,
                destination.longitude,
                destination.latitude,
            )
            TravelMode.DRIVE -> String.format(
                Locale.US,
                "https://routing.openstreetmap.de/routed-car/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                origin.longitude,
                origin.latitude,
                destination.longitude,
                destination.latitude,
            )
        }
        val fallbackUrl = String.format(
            Locale.US,
            "https://router.project-osrm.org/route/v1/%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
            mode.osrmProfile,
            origin.longitude,
            origin.latitude,
            destination.longitude,
            destination.latitude,
        )
        return listOf(
            RouteEndpointCandidate(url = primaryUrl, isCarOnlyFallback = false),
            RouteEndpointCandidate(url = fallbackUrl, isCarOnlyFallback = true),
        )
    }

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
            val candidates = buildEndpointCandidates(origin, destination, mode)
            var remote: ActiveNavigationRoute? = null
            for (candidate in candidates) {
                remote = fetchFromEndpoint(
                    url = candidate.url,
                    destination = destination,
                    mode = mode,
                    isCarOnlyFallback = candidate.isCarOnlyFallback,
                )
                if (remote != null) break
            }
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

    private fun fetchFromEndpoint(
        url: String,
        destination: Machine,
        mode: TravelMode,
        isCarOnlyFallback: Boolean,
    ): ActiveNavigationRoute? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4_500
            readTimeout = 4_500
            setRequestProperty("User-Agent", "KaucjomatGO-Android/1.0")
        }
        try {
            if (connection.responseCode !in 200..299) {
                null
            } else {
                val body = readBoundedUtf8(connection.inputStream, MAX_ROUTE_RESPONSE_BYTES)
                    ?: return@runCatching null
                parseOsrmRouteJson(
                    rawJson = body,
                    destination = destination,
                    mode = mode,
                    isCarOnlyFallback = isCarOnlyFallback,
                )
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun readBoundedUtf8(stream: InputStream, maxBytes: Int): String? = stream.use { input ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        out.toString(Charsets.UTF_8.name())
    }

    internal fun parseOsrmRouteJson(
        rawJson: String,
        destination: Machine,
        mode: TravelMode,
        isCarOnlyFallback: Boolean = false,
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

        val safeDistance = max(1, distanceMeters)
        val durationMinutes = computeRouteDurationMinutes(
            distanceMeters = safeDistance,
            durationSeconds = durationSeconds,
            mode = mode,
            isCarOnlyFallback = isCarOnlyFallback,
        )

        ActiveNavigationRoute(
            targetMachine = destination,
            travelMode = mode,
            points = points,
            distanceMeters = safeDistance,
            durationMinutes = durationMinutes,
            isFallbackLine = false,
        )
    }.getOrNull()

    private fun computeRouteDurationMinutes(
        distanceMeters: Int,
        durationSeconds: Double,
        mode: TravelMode,
        isCarOnlyFallback: Boolean,
    ): Int {
        if (mode == TravelMode.WALK) {
            val impliedSpeedMps = if (durationSeconds > 0.0) distanceMeters / durationSeconds else Double.POSITIVE_INFINITY
            if (isCarOnlyFallback || impliedSpeedMps > MAX_PLAUSIBLE_WALK_SPEED_MPS) {
                return max(1, (distanceMeters / WALKING_METERS_PER_MINUTE).roundToInt())
            }
        }
        return max(1, (durationSeconds / 60.0).roundToInt())
    }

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
            TravelMode.WALK -> WALKING_METERS_PER_MINUTE
            TravelMode.DRIVE -> DRIVING_METERS_PER_MINUTE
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
