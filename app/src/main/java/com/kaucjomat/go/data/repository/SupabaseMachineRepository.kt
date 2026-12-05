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
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repozytorium kaucjomatów pobierające dane z Supabase (z bezpiecznym fallbackiem na dane lokalne).
 */
class SupabaseMachineRepository : MachineRepository {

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

        return runCatching {
            val dtos = if (userLocation != null) {
                val params = buildJsonObject {
                    put("user_lat", userLocation.latitude)
                    put("user_lng", userLocation.longitude)
                    put("max_distance_meters", 200_000)
                }
                client.postgrest.rpc("get_nearest_machines", params).decodeList<MachineDto>()
            } else {
                client.postgrest.from("machines").select().decodeList<MachineDto>()
            }

            val machines = dtos.map { dto ->
                val domain = dto.toDomain()
                if (domain.distanceMeters == null && userLocation != null) {
                    domain.copy(
                        distanceMeters = distanceMetersBetween(
                            userLocation.latitude,
                            userLocation.longitude,
                            domain.latitude,
                            domain.longitude,
                        ),
                    )
                } else {
                    domain
                }
            }

            machines.ifEmpty { SampleMachines.withDistancesFrom(userLocation) }
        }.recoverCatching {
            SampleMachines.withDistancesFrom(userLocation)
        }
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
            client.postgrest
                .rpc("mark_machine_emptied", params)
                .decodeAs<MachineDto>()
                .toDomain()
        }
    }
}
