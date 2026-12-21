package com.kaucjomat.go.data.remote

import com.kaucjomat.go.domain.model.CommunityTrafficSnapshot
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap

private const val TRAFFIC_CACHE_TTL_MS = 5L * 60L * 1000L
private const val TRAFFIC_CACHE_MAX_ENTRIES = 120

private data class CachedTrafficEntry(
    val snapshot: CommunityTrafficSnapshot,
    val fetchedAtMs: Long,
)

/**
 * Pobiera w pełni anonimowe agregaty aktywności punktu z funkcji RPC `get_machine_public_traffic`.
 * Zwraca `null` w trybie offline/demo lub przed wdrożeniem migracji — aplikacja płynnie przełącza się na model pory dnia.
 */
object MachineTrafficRepository {

    private val cache = ConcurrentHashMap<Long, CachedTrafficEntry>()

    suspend fun loadPublicTraffic(
        machineId: Long,
        forceRefresh: Boolean = false,
    ): CommunityTrafficSnapshot? {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            cache[machineId]?.let { cached ->
                if ((now - cached.fetchedAtMs) < TRAFFIC_CACHE_TTL_MS) {
                    return cached.snapshot
                }
                cache.remove(machineId)
            }
        }

        val client = SupabaseClientProvider.client ?: return null
        val parsed = runCatching {
            val result = client.postgrest.rpc(
                function = "get_machine_public_traffic",
                parameters = buildJsonObject {
                    put("p_machine_id", machineId)
                },
            )
            val jsonElement = result.decodeAs<JsonElement>()
            parseTrafficJson(jsonElement)
        }.getOrNull() ?: return null

        if (cache.size >= TRAFFIC_CACHE_MAX_ENTRIES) {
            cache.clear()
        }
        cache[machineId] = CachedTrafficEntry(parsed, System.currentTimeMillis())
        return parsed
    }

    fun invalidateMachine(machineId: Long) {
        cache.remove(machineId)
    }

    internal fun parseTrafficJson(element: JsonElement): CommunityTrafficSnapshot? = runCatching {
        val obj = element.jsonObject
        val totalSamples = obj["total_samples"]?.jsonPrimitive?.intOrNull ?: 0
        val lastHourPackages = obj["last_hour_packages"]?.jsonPrimitive?.intOrNull ?: 0
        val lastHourReports = obj["last_hour_reports"]?.jsonPrimitive?.intOrNull ?: 0
        val hourlyObj = obj["hourly_activity"]?.jsonObject
        val hourlyMap = buildMap {
            hourlyObj?.forEach { (k, v) ->
                val hour = k.toIntOrNull()
                val score = v.jsonPrimitive.intOrNull
                if (hour != null && score != null && hour in 0..23 && score > 0) {
                    put(hour, score)
                }
            }
        }
        CommunityTrafficSnapshot(
            totalSamples = totalSamples.coerceAtLeast(0),
            lastHourPackages = lastHourPackages.coerceAtLeast(0),
            lastHourReports = lastHourReports.coerceAtLeast(0),
            hourlyActivity = hourlyMap,
        )
    }.getOrNull()
}
