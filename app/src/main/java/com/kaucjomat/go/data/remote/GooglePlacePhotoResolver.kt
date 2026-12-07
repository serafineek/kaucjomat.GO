package com.kaucjomat.go.data.remote

import android.content.Context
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
 * Bezpieczna warstwa zapytań do Google Places API (New) z twardą ochroną limitu API:
 * - trwały cache pozytywny i negatywny (30 dni) w pamięci urządzenia,
 * - dzienny i 30-dniowy limit zapytań per urządzenie,
 * - natychmiastowy bezpiecznik (circuit breaker 24h) przy HTTP 403/429.
 */
object GooglePlacePhotoResolver {

    internal const val MAX_DAILY_REQUESTS = 20
    internal const val MAX_MONTHLY_REQUESTS = 150
    internal const val DAY_MS = 24L * 60L * 60L * 1000L
    internal const val MONTH_MS = 30L * DAY_MS
    internal const val NEGATIVE_CACHE_TTL_MS = 30L * DAY_MS
    internal const val LOCKOUT_TTL_MS = DAY_MS

    private const val PREFS_NAME = "google_places_quota_guard"
    private const val KEY_DAY_START = "day_window_start"
    private const val KEY_DAY_COUNT = "day_request_count"
    private const val KEY_MONTH_START = "month_window_start"
    private const val KEY_MONTH_COUNT = "month_request_count"
    private const val KEY_LOCKED_UNTIL = "quota_locked_until"
    private const val KEY_CACHE_PREFIX = "query_"
    private const val KEY_CACHE_TS_PREFIX = "query_ts_"
    private const val NO_PHOTO_SENTINEL = "__NO_PHOTO__"

    private val memoryCache = ConcurrentHashMap<String, String>()
    private val quotaLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var memDayStartMs = 0L

    @Volatile
    private var memDayCount = 0

    @Volatile
    private var memMonthStartMs = 0L

    @Volatile
    private var memMonthCount = 0

    @Volatile
    private var memLockedUntilMs = 0L

    val isConfigured: Boolean
        get() = BuildConfig.GOOGLE_PLACES_API_KEY.isNotBlank()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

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
        getCachedResult(cacheKey)?.let { cached ->
            return if (cached == NO_PHOTO_SENTINEL) null else cached
        }

        if (!tryAcquireQuotaSlot()) {
            return null
        }

        var hitRateOrQuotaLimit = false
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
                    val code = connection.responseCode
                    when {
                        code == 403 || code == 429 -> {
                            hitRateOrQuotaLimit = true
                            null
                        }
                        code !in 200..299 -> null
                        else -> {
                            val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                            extractPhotoMediaUrl(responseBody, apiKey)
                        }
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

        if (hitRateOrQuotaLimit) {
            tripQuotaCircuitBreaker()
            return null
        }

        storeCachedResult(cacheKey, resolved ?: NO_PHOTO_SENTINEL)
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
                val code = connection.responseCode
                if (code == 403 || code == 429) {
                    tripQuotaCircuitBreaker()
                    null
                } else if (code !in 200..299) {
                    null
                } else {
                    connection.inputStream.use { it.readBytes() }.takeIf { it.isNotEmpty() }
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    internal fun tryAcquireQuotaSlot(nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(quotaLock) {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lockedUntil = prefs?.getLong(KEY_LOCKED_UNTIL, memLockedUntilMs) ?: memLockedUntilMs
        if (nowMs < lockedUntil) return@synchronized false

        var dayStart = prefs?.getLong(KEY_DAY_START, memDayStartMs) ?: memDayStartMs
        var dayCount = prefs?.getInt(KEY_DAY_COUNT, memDayCount) ?: memDayCount
        if (dayStart <= 0L || (nowMs - dayStart) >= DAY_MS) {
            dayStart = nowMs
            dayCount = 0
        }

        var monthStart = prefs?.getLong(KEY_MONTH_START, memMonthStartMs) ?: memMonthStartMs
        var monthCount = prefs?.getInt(KEY_MONTH_COUNT, memMonthCount) ?: memMonthCount
        if (monthStart <= 0L || (nowMs - monthStart) >= MONTH_MS) {
            monthStart = nowMs
            monthCount = 0
        }

        if (dayCount >= MAX_DAILY_REQUESTS || monthCount >= MAX_MONTHLY_REQUESTS) {
            return@synchronized false
        }

        dayCount += 1
        monthCount += 1
        memDayStartMs = dayStart
        memDayCount = dayCount
        memMonthStartMs = monthStart
        memMonthCount = monthCount

        prefs?.edit()
            ?.putLong(KEY_DAY_START, dayStart)
            ?.putInt(KEY_DAY_COUNT, dayCount)
            ?.putLong(KEY_MONTH_START, monthStart)
            ?.putInt(KEY_MONTH_COUNT, monthCount)
            ?.apply()

        true
    }

    internal fun tripQuotaCircuitBreaker(nowMs: Long = System.currentTimeMillis()) {
        synchronized(quotaLock) {
            val lockedUntil = nowMs + LOCKOUT_TTL_MS
            memLockedUntilMs = lockedUntil
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.putLong(KEY_LOCKED_UNTIL, lockedUntil)
                ?.apply()
        }
    }

    internal fun resetQuotaStateForTests() {
        synchronized(quotaLock) {
            memDayStartMs = 0L
            memDayCount = 0
            memMonthStartMs = 0L
            memMonthCount = 0
            memLockedUntilMs = 0L
            memoryCache.clear()
        }
    }

    private fun getCachedResult(cacheKey: String, nowMs: Long = System.currentTimeMillis()): String? {
        memoryCache[cacheKey]?.let { return it }
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return null
        val persisted = prefs.getString("$KEY_CACHE_PREFIX$cacheKey", null) ?: return null
        val savedAt = prefs.getLong("$KEY_CACHE_TS_PREFIX$cacheKey", 0L)
        if (persisted == NO_PHOTO_SENTINEL && (nowMs - savedAt) >= NEGATIVE_CACHE_TTL_MS) {
            return null
        }
        memoryCache[cacheKey] = persisted
        return persisted
    }

    private fun storeCachedResult(cacheKey: String, value: String, nowMs: Long = System.currentTimeMillis()) {
        memoryCache[cacheKey] = value
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString("$KEY_CACHE_PREFIX$cacheKey", value)
            ?.putLong("$KEY_CACHE_TS_PREFIX$cacheKey", nowMs)
            ?.apply()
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
