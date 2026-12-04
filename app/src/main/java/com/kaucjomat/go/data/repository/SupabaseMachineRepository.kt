package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.MachineDto
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.repository.MachineRepository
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
                    put("max_distance_meters", 50_000)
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
}
