package com.kaucjomat.go.data.remote

import com.kaucjomat.go.BuildConfig
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL

/**
 * Kontrakt wyzwalania powiadomienia push do sklepu po zgłoszeniu przepełnienia kaucjomatu.
 */
fun interface StoreOverflowNotifier {
    suspend fun notifyOverflow(machineId: Long, note: String?)
}

/**
 * Wywołuje Supabase Edge Function `notify-store-overflow` po zapisaniu zgłoszenia przepełnienia.
 */
class SupabaseOverflowNotifier : StoreOverflowNotifier {

    override suspend fun notifyOverflow(machineId: Long, note: String?) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isBlank() || anonKey.isBlank()) return

        val accessToken = SupabaseClientProvider.client?.auth?.currentAccessTokenOrNull() ?: anonKey
        val payload = buildOverflowPayload(machineId = machineId, note = note)

        withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL("$baseUrl/functions/v1/notify-store-overflow").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("apikey", anonKey)
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                connection.responseCode
                connection.disconnect()
            }
        }
    }

    companion object {
        fun buildOverflowPayload(machineId: Long, note: String?): String {
            val cleanNote = note?.trim()?.takeIf { it.isNotBlank() }
                ?: "Użytkownik zgłosił przepełnienie automatu (100%)."
            return buildJsonObject {
                put("machine_id", machineId)
                put("title", "Kaucjomat pełny – wymagana obsługa")
                put("message", cleanNote)
            }.toString()
        }
    }
}
