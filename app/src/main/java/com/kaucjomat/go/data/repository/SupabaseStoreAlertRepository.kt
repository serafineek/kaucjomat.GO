package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleStoreAlerts
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.AlertDto
import com.kaucjomat.go.domain.model.StoreAlert
import com.kaucjomat.go.domain.repository.StoreAlertRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Repozytorium alertów sklepu korzystające z tabeli `public.alerts` i `public.device_tokens`
 * w Supabase (bezpieczne zamykanie kanału Realtime i brak wstrzykiwania fałszywych alertów w produkcji).
 */
class SupabaseStoreAlertRepository : StoreAlertRepository {

    private val refreshTrigger = MutableStateFlow(0L)

    override fun observeAlerts(machineId: Long): Flow<List<StoreAlert>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleStoreAlerts.observeAlerts(machineId))
            return@flow
        }

        emit(fetchRemoteAlerts(client, machineId) ?: emptyList())

        val channel = client.realtime.channel("alerts-live-${machineId}-${System.currentTimeMillis()}")
        try {
            val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "alerts"
            }
            channel.subscribe()
            changes.collect {
                fetchRemoteAlerts(client, machineId)?.let { emit(it) }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            refreshTrigger.collect {
                fetchRemoteAlerts(client, machineId)?.let { emit(it) }
            }
        } finally {
            withContext(NonCancellable) {
                runCatching { channel.unsubscribe() }
                runCatching { client.realtime.removeChannel(channel) }
            }
        }
    }

    override suspend fun resolveAlert(alertId: Long): Result<Unit> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val ok = SampleStoreAlerts.resolveAlert(alertId)
            return if (ok) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Nie znaleziono alertu o id $alertId."))
            }
        }

        return runCatching {
            val updated = client.postgrest.from("alerts").update(
                {
                    set("is_resolved", true)
                    set("resolved_at", Instant.now().toString())
                },
            ) {
                filter { eq("id", alertId) }
                select()
            }.decodeList<AlertDto>()
            if (updated.isEmpty()) {
                error("Nie udało się oznaczyć alertu jako obsłużonego (brak uprawnień lub nie istnieje).")
            }
            refreshTrigger.update { it + 1 }
        }
    }

    override fun observePushEnabled(): Flow<Boolean> = SampleStoreAlerts.observePushEnabled()

    override suspend fun setPushEnabled(enabled: Boolean): Result<Unit> {
        SampleStoreAlerts.setPushEnabled(enabled)
        val client = SupabaseClientProvider.client ?: return Result.success(Unit)
        val userId = client.auth.currentUserOrNull()?.id
            ?: return Result.failure(IllegalStateException("Zaloguj się, aby zmienić ustawienia powiadomień."))

        return runCatching {
            client.postgrest.from("device_tokens").update(
                {
                    set("push_enabled", enabled)
                    set("updated_at", Instant.now().toString())
                },
            ) {
                filter { eq("user_id", userId) }
            }
        }
    }

    private suspend fun fetchRemoteAlerts(
        client: io.github.jan.supabase.SupabaseClient,
        machineId: Long,
    ): List<StoreAlert>? = try {
        client.postgrest.from("alerts")
            .select {
                filter { eq("machine_id", machineId) }
                order(column = "created_at", order = Order.DESCENDING)
            }
            .decodeList<AlertDto>()
            .map { it.toDomain() }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Exception) {
        null
    }
}
