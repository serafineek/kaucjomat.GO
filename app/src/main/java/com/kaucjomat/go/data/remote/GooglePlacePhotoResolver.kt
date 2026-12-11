package com.kaucjomat.go.data.remote

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.kaucjomat.go.BuildConfig
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Wynik próby pobrania zdjęcia z rozróżnieniem na trwały brak zdjęcia vs błąd przejściowy/limit,
 * aby przejściowe błędy sieci nigdy nie zatruwały 30-dniowego cache negatywnego.
 */
sealed interface PlacePhotoResolveResult {
    data class RemoteStorageUrl(val url: String) : PlacePhotoResolveResult
    data class MapillaryStreetViewUrl(
        val url: String,
        val attribution: String = DEFAULT_MAPILLARY_ATTRIBUTION,
    ) : PlacePhotoResolveResult
    data class ResourceName(val resourceName: String) : PlacePhotoResolveResult
    data object ConfirmedNotFound : PlacePhotoResolveResult
    data object QuotaOrCircuitBlocked : PlacePhotoResolveResult
    data object TransientError : PlacePhotoResolveResult
}

internal const val DEFAULT_MAPILLARY_ATTRIBUTION = "Widok okolicy • Mapillary (CC BY-SA)"

/**
 * Bezpieczna warstwa pobierania zdjęć lokalizacji:
 * 1. Preferowany tryb produkcyjny: wywołanie Supabase Edge Function `resolve-place-photo`
 *    (klucz `GOOGLE_PLACES_API_KEY` pozostaje wyłącznie po stronie serwera - nigdy nie trafia do APK ani do bazy).
 * 2. Awaryjny tryb bezpośredni: przekazuje klucz WYŁĄCZNIE w nagłówkach HTTP (`X-Goog-Api-Key`,
 *    `X-Android-Package`, `X-Android-Cert`), nigdy nie zapisuje `?key=` w URL ani w bazie,
 *    waliduje format nazwy zasobu i ogranicza rozmiar pobieranego obrazu (maks. 5 MB).
 */
object GooglePlacePhotoResolver {

    internal const val MAX_DAILY_REQUESTS = 120
    internal const val MAX_MONTHLY_REQUESTS = 2000
    internal const val DAY_MS = 24L * 60L * 60L * 1000L
    internal const val MONTH_MS = 30L * DAY_MS
    internal const val NEGATIVE_CACHE_TTL_MS = 3L * DAY_MS
    internal const val MAPILLARY_MEMORY_TTL_MS = 2L * 60L * 60L * 1000L
    internal const val LOCKOUT_TTL_MS = 60L * 60L * 1000L

    private const val MAX_DOWNLOAD_BYTES = 5 * 1024 * 1024 // 5 MB
    private const val PREFS_NAME = "google_places_quota_guard"
    private const val KEY_DAY_START = "day_window_start"
    private const val KEY_DAY_COUNT = "day_request_count"
    private const val KEY_MONTH_START = "month_window_start"
    private const val KEY_MONTH_COUNT = "month_request_count"
    private const val KEY_LOCKED_UNTIL = "quota_locked_until"
    private const val KEY_CACHE_PREFIX = "query_"
    private const val KEY_CACHE_TS_PREFIX = "query_ts_"
    private const val NO_PHOTO_SENTINEL = "__NO_PHOTO__"
    private const val MAX_MEMORY_CACHE_ENTRIES = 256

    private val PHOTO_RESOURCE_REGEX = Regex("^places/[A-Za-z0-9_.-]+/photos/[A-Za-z0-9_.-]+$")

    private data class CacheEntry(
        val value: String,
        val savedAtMs: Long,
        val isMapillary: Boolean = false,
        val attribution: String? = null,
    )

    private val memoryCache = object : LinkedHashMap<String, CacheEntry>(
        MAX_MEMORY_CACHE_ENTRIES + 1,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>?): Boolean =
            size > MAX_MEMORY_CACHE_ENTRIES
    }
    private val cacheLock = Any()
    private val quotaLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cachedCertSha1: String? = null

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
        get() = SupabaseClientProvider.isConfigured

    fun init(context: Context) {
        appContext = context.applicationContext
        cachedCertSha1 = computeAppSigningCertSha1(context.applicationContext)
    }

    suspend fun resolvePhoto(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        machineId: Long? = null,
    ): PlacePhotoResolveResult {
        if (!latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            return PlacePhotoResolveResult.ConfirmedNotFound
        }

        val queryText = "$storeName, $address".trim(' ', ',')
        if (queryText.isBlank()) return PlacePhotoResolveResult.ConfirmedNotFound

        val cacheKey = "mly|${machineId ?: 0L}|$latitude|$longitude"
        getCachedEntry(cacheKey)?.let { cached ->
            return when {
                cached.value == NO_PHOTO_SENTINEL -> PlacePhotoResolveResult.ConfirmedNotFound
                cached.isMapillary && cached.value.startsWith("https://") ->
                    PlacePhotoResolveResult.MapillaryStreetViewUrl(
                        url = cached.value,
                        attribution = cached.attribution ?: DEFAULT_MAPILLARY_ATTRIBUTION,
                    )
                cached.value.startsWith("https://") && !cached.value.contains("key=") ->
                    PlacePhotoResolveResult.RemoteStorageUrl(cached.value)
                else -> PlacePhotoResolveResult.TransientError
            }
        }

        if (!SupabaseClientProvider.isConfigured) {
            return PlacePhotoResolveResult.TransientError
        }

        if (!tryAcquireQuotaSlot()) {
            return PlacePhotoResolveResult.QuotaOrCircuitBlocked
        }

        // Wyłącznie ścieżka serwerowa przez Edge Function `resolve-place-photo` (Mapillary CC BY-SA 4.0)
        val serverResult = resolveViaEdgeFunction(
            storeName = storeName,
            address = address,
            latitude = latitude,
            longitude = longitude,
            machineId = machineId,
        ) ?: return PlacePhotoResolveResult.TransientError

        when (serverResult) {
            is PlacePhotoResolveResult.RemoteStorageUrl -> storeCachedResult(cacheKey, serverResult.url)
            is PlacePhotoResolveResult.MapillaryStreetViewUrl -> storeMemoryOnlyMapillary(
                cacheKey = cacheKey,
                url = serverResult.url,
                attribution = serverResult.attribution,
            )
            PlacePhotoResolveResult.ConfirmedNotFound -> storeCachedResult(cacheKey, NO_PHOTO_SENTINEL)
            PlacePhotoResolveResult.QuotaOrCircuitBlocked -> tripQuotaCircuitBreaker()
            else -> Unit
        }
        return serverResult
    }

    private suspend fun resolveViaEdgeFunction(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        machineId: Long?,
    ): PlacePhotoResolveResult? {
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isBlank() || anonKey.isBlank()) return null
        if (!baseUrl.startsWith("https://")) return null
        val bearerToken = SupabaseClientProvider.client?.auth?.currentAccessTokenOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: anonKey

        return withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject {
                    if (machineId != null && machineId > 0L) put("machine_id", machineId)
                    put("store_name", storeName.trim())
                    put("address", address.trim())
                    put("latitude", latitude)
                    put("longitude", longitude)
                }.toString()

                val connection = (URL("$baseUrl/functions/v1/resolve-place-photo").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 6_000
                    readTimeout = 8_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("apikey", anonKey)
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }

                try {
                    connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    val code = connection.responseCode
                    if (code == 404) {
                        return@runCatching null
                    }
                    if (code == 401 || code == 403 || code == 429) {
                        return@runCatching PlacePhotoResolveResult.QuotaOrCircuitBlocked
                    }
                    if (code !in 200..299) {
                        return@runCatching PlacePhotoResolveResult.TransientError
                    }
                    val raw = connection.inputStream.bufferedReader().use { it.readText() }
                    val obj = Json.parseToJsonElement(raw).jsonObject
                    val status = obj["status"]?.jsonPrimitive?.content.orEmpty()
                    val photoUrl = obj["photo_url"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val source = obj["source"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val attribution = obj["attribution"]?.jsonPrimitive?.content?.trim().orEmpty()
                    when (status) {
                        "found" -> when {
                            !photoUrl.startsWith("https://") || photoUrl.contains("key=") ->
                                PlacePhotoResolveResult.ConfirmedNotFound
                            source.equals("mapillary", ignoreCase = true) ->
                                PlacePhotoResolveResult.MapillaryStreetViewUrl(
                                    url = photoUrl,
                                    attribution = attribution.ifBlank { DEFAULT_MAPILLARY_ATTRIBUTION },
                                )
                            else -> PlacePhotoResolveResult.RemoteStorageUrl(photoUrl)
                        }
                        "not_found" -> PlacePhotoResolveResult.ConfirmedNotFound
                        "quota_blocked" -> PlacePhotoResolveResult.QuotaOrCircuitBlocked
                        "unavailable" -> PlacePhotoResolveResult.TransientError
                        else -> PlacePhotoResolveResult.TransientError
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }
    }

    private suspend fun resolveDirectPlaceResource(
        queryText: String,
        latitude: Double,
        longitude: Double,
        apiKey: String,
    ): PlacePhotoResolveResult = withContext(Dispatchers.IO) {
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
                setRequestProperty("X-Goog-FieldMask", "places.photos.name")
                applyAndroidRestrictionHeaders(this)
            }

            try {
                connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                when {
                    code == 403 || code == 429 -> PlacePhotoResolveResult.QuotaOrCircuitBlocked
                    code !in 200..299 -> PlacePhotoResolveResult.TransientError
                    else -> {
                        val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                        val resourceName = extractPhotoResourceName(responseBody)
                        if (resourceName != null) {
                            PlacePhotoResolveResult.ResourceName(resourceName)
                        } else {
                            PlacePhotoResolveResult.ConfirmedNotFound
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
        }.getOrElse { PlacePhotoResolveResult.TransientError }
    }

    internal suspend fun downloadPhotoBytesForResource(resourceName: String): ByteArray? {
        if (!PHOTO_RESOURCE_REGEX.matches(resourceName)) return null
        val apiKey = BuildConfig.GOOGLE_PLACES_API_KEY.trim()
        if (apiKey.isBlank()) return null
        if (isCircuitBreakerOpen()) return null

        val mediaUrl = "https://places.googleapis.com/v1/$resourceName/media?maxWidthPx=640"
        return withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    instanceFollowRedirects = true
                    setRequestProperty("X-Goog-Api-Key", apiKey)
                    applyAndroidRestrictionHeaders(this)
                }
                try {
                    val code = connection.responseCode
                    when {
                        code == 403 || code == 429 -> {
                            tripQuotaCircuitBreaker()
                            null
                        }
                        code !in 200..299 -> null
                        else -> readBoundedBytes(connection.inputStream, MAX_DOWNLOAD_BYTES)
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }
    }

    private fun readBoundedBytes(stream: java.io.InputStream, maxBytes: Int): ByteArray? = stream.use { input ->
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
        out.toByteArray().takeIf { it.isNotEmpty() }
    }

    private fun applyAndroidRestrictionHeaders(connection: HttpURLConnection) {
        val pkg = appContext?.packageName
        if (!pkg.isNullOrBlank()) {
            connection.setRequestProperty("X-Android-Package", pkg)
        }
        val sha1 = cachedCertSha1
        if (!sha1.isNullOrBlank()) {
            connection.setRequestProperty("X-Android-Cert", sha1)
        }
    }

    @Suppress("DEPRECATION")
    private fun computeAppSigningCertSha1(context: Context): String? = runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString("") { "%02X".format(it) }
    }.getOrNull()

    private fun isCircuitBreakerOpen(nowMs: Long = System.currentTimeMillis()): Boolean = synchronized(quotaLock) {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lockedUntil = prefs?.getLong(KEY_LOCKED_UNTIL, memLockedUntilMs) ?: memLockedUntilMs
        nowMs < lockedUntil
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
        }
        synchronized(cacheLock) {
            memoryCache.clear()
        }
    }

    private fun getCachedEntry(cacheKey: String, nowMs: Long = System.currentTimeMillis()): CacheEntry? {
        synchronized(cacheLock) {
            memoryCache.get(cacheKey)?.let { entry ->
                val ttl = when {
                    entry.isMapillary -> MAPILLARY_MEMORY_TTL_MS
                    entry.value == NO_PHOTO_SENTINEL -> NEGATIVE_CACHE_TTL_MS
                    else -> Long.MAX_VALUE
                }
                if (ttl == Long.MAX_VALUE || (nowMs - entry.savedAtMs) < ttl) {
                    return entry
                }
                memoryCache.remove(cacheKey)
            }
        }
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return null
        val persisted = prefs.getString("$KEY_CACHE_PREFIX$cacheKey", null) ?: return null
        if (persisted.contains("key=")) {
            prefs.edit().remove("$KEY_CACHE_PREFIX$cacheKey").remove("$KEY_CACHE_TS_PREFIX$cacheKey").apply()
            return null
        }
        val savedAt = prefs.getLong("$KEY_CACHE_TS_PREFIX$cacheKey", 0L)
        if (persisted == NO_PHOTO_SENTINEL && (nowMs - savedAt) >= NEGATIVE_CACHE_TTL_MS) {
            return null
        }
        val entry = CacheEntry(value = persisted, savedAtMs = savedAt)
        synchronized(cacheLock) {
            memoryCache.put(cacheKey, entry)
        }
        return entry
    }

    private fun storeMemoryOnlyMapillary(
        cacheKey: String,
        url: String,
        attribution: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        synchronized(cacheLock) {
            memoryCache.put(
                cacheKey,
                CacheEntry(
                    value = url,
                    savedAtMs = nowMs,
                    isMapillary = true,
                    attribution = attribution,
                ),
            )
        }
    }

    private fun storeCachedResult(cacheKey: String, value: String, nowMs: Long = System.currentTimeMillis()) {
        if (value.contains("key=")) return
        synchronized(cacheLock) {
            memoryCache.put(cacheKey, CacheEntry(value, nowMs))
        }
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString("$KEY_CACHE_PREFIX$cacheKey", value)
            ?.putLong("$KEY_CACHE_TS_PREFIX$cacheKey", nowMs)
            ?.apply()
    }

    internal fun extractPhotoResourceName(rawJson: String): String? = runCatching {
        val root = Json.parseToJsonElement(rawJson).jsonObject
        val firstPlace = root["places"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
        val firstPhoto = firstPlace["photos"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
        val photoResourceName = firstPhoto["name"]?.jsonPrimitive?.content?.trim() ?: return null
        photoResourceName.takeIf { PHOTO_RESOURCE_REGEX.matches(it) }
    }.getOrNull()
}
