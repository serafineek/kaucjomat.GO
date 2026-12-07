package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.MachineDto
import com.kaucjomat.go.data.remote.dto.UpsertMachineRequest
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.repository.MachineRepository
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import com.kaucjomat.go.location.UserLocation
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.roundToInt

private const val SUPABASE_PAGE_SIZE = 1_000
private const val SUPABASE_MAX_PAGES = 50
private const val CACHE_TTL_MS = 120_000L

/**
 * Repozytorium kaucjomatów pobierające pełną bazę dla Polski z Supabase z paginacją
 * (oraz bezpiecznym fallbackiem na dane lokalne z `poland_machines.json`).
 */
class SupabaseMachineRepository : MachineRepository {

    private val cacheMutex = Mutex()

    @Volatile
    private var cachedMachines: List<Machine> = emptyList()

    @Volatile
    private var lastFetchedAtMs: Long = 0L

    override fun observeMachines(userLocation: UserLocation?): Flow<List<Machine>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleMachines.observeWithDistancesFrom(userLocation))
            return@flow
        }

        emit(fetchMachines(userLocation).getOrElse { SampleMachines.withDistancesFrom(userLocation) })

        val channel = client.realtime.channel("machines-live-${System.currentTimeMillis()}")
        try {
            val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "machines"
            }
            channel.subscribe()
            changes.collect {
                invalidateCache()
                emit(fetchMachines(userLocation).getOrElse { SampleMachines.withDistancesFrom(userLocation) })
            }
        } catch (_: Exception) {
            // Jeśli Realtime jest niedostępny, aplikacja pozostaje na ostatnio pobranych danych.
        } finally {
            runCatching { channel.unsubscribe() }
        }
    }

    override suspend fun fetchMachines(userLocation: UserLocation?): Result<List<Machine>> {
        val client = SupabaseClientProvider.client
            ?: return Result.success(SampleMachines.withDistancesFrom(userLocation))

        val cached = cachedMachines
        val now = System.currentTimeMillis()
        if (cached.isNotEmpty() && (now - lastFetchedAtMs) < CACHE_TTL_MS) {
            return Result.success(sortWithDistances(cached, userLocation))
        }

        return runCatching {
            cacheMutex.withLock {
                val freshNow = System.currentTimeMillis()
                val existing = cachedMachines
                val baseList = if (existing.isNotEmpty() && (freshNow - lastFetchedAtMs) < CACHE_TTL_MS) {
                    existing
                } else {
                    val allDtos = mutableListOf<MachineDto>()
                    for (page in 0 until SUPABASE_MAX_PAGES) {
                        val from = (page * SUPABASE_PAGE_SIZE).toLong()
                        val to = from + SUPABASE_PAGE_SIZE - 1L
                        val batch = client.postgrest.from("machines")
                            .select {
                                order(column = "id", order = Order.ASCENDING)
                                range(from = from, to = to)
                            }
                            .decodeList<MachineDto>()
                        allDtos.addAll(batch)
                        if (batch.size < SUPABASE_PAGE_SIZE) break
                    }

                    val loaded = allDtos.map { it.toDomain() }
                    if (loaded.isNotEmpty()) {
                        cachedMachines = loaded
                        lastFetchedAtMs = System.currentTimeMillis()
                    }
                    loaded
                }

                if (baseList.isEmpty()) {
                    SampleMachines.withDistancesFrom(userLocation)
                } else {
                    sortWithDistances(baseList, userLocation)
                }
            }
        }.recoverCatching {
            SampleMachines.withDistancesFrom(userLocation)
        }
    }

    private fun invalidateCache() {
        lastFetchedAtMs = 0L
    }

    private fun sortWithDistances(
        machines: List<Machine>,
        userLocation: UserLocation?,
    ): List<Machine> {
        if (userLocation == null) return machines
        return machines.map { machine ->
            val distance = distanceMetersBetween(
                lat1 = userLocation.latitude,
                lon1 = userLocation.longitude,
                lat2 = machine.latitude,
                lon2 = machine.longitude,
            )
            machine.copy(distanceMeters = distance)
        }.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    }

    override suspend fun upsertMachine(input: MachineUpsertInput): Result<Machine> {
        val cleanCode = input.code.trim()
        val cleanName = input.name.trim()
        val cleanStore = input.storeName.trim()
        val cleanAddress = input.address.trim()
        if (cleanCode.isBlank() || cleanName.isBlank() || cleanStore.isBlank() || cleanAddress.isBlank()) {
            return Result.failure(IllegalArgumentException("Uzupełnij kod, nazwę, sklep oraz adres kaucjomatu."))
        }
        if (input.latitude !in -90.0..90.0 || input.longitude !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Podaj poprawne współrzędne GPS kaucjomatu."))
        }
        if (input.capacity <= 0) {
            return Result.failure(IllegalArgumentException("Pojemność automatu musi być dodatnia."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            val saved = SampleMachines.upsertMachine(input)
                ?: return Result.failure(IllegalArgumentException("Nie znaleziono kaucjomatu o id ${input.id}."))
            return Result.success(saved)
        }

        val payload = UpsertMachineRequest(
            code = cleanCode,
            name = cleanName,
            storeName = cleanStore,
            address = cleanAddress,
            latitude = input.latitude,
            longitude = input.longitude,
            status = input.status.dbValue,
            fillPct = input.fillPct.coerceIn(0, 100),
            openingHours = input.openingHours.trim().ifBlank { "06:00-22:00" },
            capacity = input.capacity,
            photoUrl = input.photoUrl,
        )

        return runCatching {
            val dto = if (input.id == null) {
                client.postgrest.from("machines")
                    .insert(payload) { select() }
                    .decodeSingle<MachineDto>()
            } else {
                client.postgrest.from("machines")
                    .update(payload) {
                        filter { eq("id", input.id) }
                        select()
                    }
                    .decodeSingle<MachineDto>()
            }
            invalidateCache()
            dto.toDomain()
        }
    }

    override suspend fun deleteMachine(machineId: Long): Result<Unit> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val removed = SampleMachines.deleteMachine(machineId)
            return if (removed) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Nie znaleziono kaucjomatu o id $machineId."))
            }
        }

        return runCatching {
            client.postgrest.from("machines")
                .delete {
                    filter { eq("id", machineId) }
                }
            invalidateCache()
        }
    }

    override suspend fun markMachineEmptied(machineId: Long): Result<Machine> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val updated = SampleMachines.markMachineEmptied(machineId)
                ?: return Result.failure(IllegalArgumentException("Nie znaleziono kaucjomatu o id $machineId."))
            return Result.success(updated)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_machine_id", machineId)
            }
            val updated = client.postgrest
                .rpc("mark_machine_emptied", params)
                .decodeAs<MachineDto>()
                .toDomain()
            invalidateCache()
            updated
        }
    }
}
