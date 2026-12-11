package com.kaucjomat.go.data.remote

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Kontrakt wyzwalania powiadomienia push do sklepu po zgłoszeniu przepełnienia kaucjomatu.
 */
fun interface StoreOverflowNotifier {
    suspend fun notifyOverflow(machineId: Long, note: String?)
}

/**
 * Powiadomienia PUSH o przepełnieniu są wyzwalane wyłącznie po stronie serwera
 * przez Supabase Database Webhook (INSERT na `public.alerts` -> Edge Function `notify-store-overflow`
 * z sekretem `OVERFLOW_WEBHOOK_SECRET`), aby aplikacja kliencka nie mogła wysyłać nieautoryzowanych PUSH-y.
 */
class SupabaseOverflowNotifier : StoreOverflowNotifier {

    override suspend fun notifyOverflow(machineId: Long, note: String?) {
        // Celowo no-op po stronie klienta: bezpieczny webhook DB na `public.alerts`
        // wyzwala Edge Function `notify-store-overflow` po stronie serwera.
    }

    companion object {
        fun buildOverflowPayload(machineId: Long, note: String?): String {
            val cleanNote = note?.trim()?.takeIf { it.isNotBlank() }
                ?: "Użytkownik zgłosił przepełnienie automatu (100%)."
            return buildJsonObject {
                put("machine_id", machineId)
                put("title", "Kaucjomat pełny - wymagana obsługa")
                put("message", cleanNote)
            }.toString()
        }
    }
}
