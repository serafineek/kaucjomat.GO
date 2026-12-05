package com.kaucjomat.go.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Pobiera darmowe, otwarte zdjęcia lokalizacji z poziomu ulicy z API KartaView (bez klucza API).
 */
object KartaViewPhotoResolver {

    private const val NO_PHOTO_SENTINEL = "__NO_PHOTO__"
    private val cache = ConcurrentHashMap<String, String>()

    suspend fun resolvePhotoUrl(
        latitude: Double,
        longitude: Double,
    ): String? {
        val cacheKey = String.format(Locale.US, "%.4f|%.4f", latitude, longitude)
        cache[cacheKey]?.let { cached ->
            return if (cached == NO_PHOTO_SENTINEL) null else cached
        }

        val resolved = withContext(Dispatchers.IO) {
            runCatching {
                val url = String.format(
                    Locale.US,
                    "https://api.kartaview.org/2.0/photo/?lat=%.6f&lng=%.6f&radius=220&itemsPerPage=1",
                    latitude,
                    longitude,
                )
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4_000
                    readTimeout = 4_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "KaucjomatGoApp/1.0")
                }
                try {
                    if (connection.responseCode !in 200..299) {
                        null
                    } else {
                        val raw = connection.inputStream.bufferedReader().use { it.readText() }
                        extractPhotoUrl(raw)
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

        cache[cacheKey] = resolved ?: NO_PHOTO_SENTINEL
        return resolved
    }

    internal fun extractPhotoUrl(rawJson: String): String? = runCatching {
        val root = Json.parseToJsonElement(rawJson).jsonObject
        val first = root["result"]
            ?.jsonObject
            ?.get("data")
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?: return null

        val rawUrl = first["fileurlLTh"]?.jsonPrimitive?.content
            ?: first["fileurlProc"]?.jsonPrimitive?.content
            ?: first["fileurlTh"]?.jsonPrimitive?.content
            ?: return null

        rawUrl.trim()
            .takeIf { it.isNotBlank() }
            ?.replace("http://", "https://")
    }.getOrNull()
}
