package com.kaucjomat.go.data.remote

import com.kaucjomat.go.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Pobiera zdjęcie lokalizacji z Google Places API (New), jeśli skonfigurowano `GOOGLE_PLACES_API_KEY`.
 */
object GooglePlacePhotoResolver {

    private const val NO_PHOTO_SENTINEL = "__NO_PHOTO__"
    private val cache = ConcurrentHashMap<String, String>()

    val isConfigured: Boolean
        get() = BuildConfig.GOOGLE_PLACES_API_KEY.isNotBlank()

    suspend fun resolvePhotoUrl(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
    ): String? {
        val apiKey = BuildConfig.GOOGLE_PLACES_API_KEY.trim()
        if (apiKey.isBlank()) return null

        val queryText = "$storeName, $address".trim(' ', ',')
        if (queryText.isBlank()) return null

        val cacheKey = "${queryText.lowercase()}|$latitude|$longitude"
        cache[cacheKey]?.let { cached ->
            return if (cached == NO_PHOTO_SENTINEL) null else cached
        }

        val resolved = withContext(Dispatchers.IO) {
            runCatching {
                val requestBody = buildJsonObject {
                    put("textQuery", queryText)
                    put("maxResultCount", 1)
                    put(
                        "locationBias",
                        buildJsonObject {
                            put(
                                "circle",
                                buildJsonObject {
                                    put(
                                        "center",
                                        buildJsonObject {
                                            put("latitude", latitude)
                                            put("longitude", longitude)
                                        },
                                    )
                                    put("radius", 300.0)
                                },
                            )
                        },
                    )
                }.toString()

                val connection = (URL("https://places.googleapis.com/v1/places:searchText").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-Goog-Api-Key", apiKey)
                    setRequestProperty("X-Goog-FieldMask", "places.photos")
                }

                try {
                    connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
                    if (connection.responseCode !in 200..299) {
                        null
                    } else {
                        val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                        extractPhotoMediaUrl(responseBody, apiKey)
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

        cache[cacheKey] = resolved ?: NO_PHOTO_SENTINEL
        return resolved
    }

    suspend fun downloadPhotoBytes(mediaUrl: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                instanceFollowRedirects = true
            }
            try {
                if (connection.responseCode !in 200..299) {
                    null
                } else {
                    connection.inputStream.use { it.readBytes() }.takeIf { it.isNotEmpty() }
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    internal fun extractPhotoMediaUrl(rawJson: String, apiKey: String): String? = runCatching {
        val root = Json.parseToJsonElement(rawJson).jsonObject
        val firstPlace = root["places"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
        val firstPhoto = firstPlace["photos"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
        val photoResourceName = firstPhoto["name"]?.jsonPrimitive?.content ?: return null
        if (photoResourceName.isBlank()) return null
        "https://places.googleapis.com/v1/$photoResourceName/media?maxWidthPx=640&key=$apiKey"
    }.getOrNull()
}
