package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.SampleStoreStats
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.StoreMachineStatsDto
import com.kaucjomat.go.domain.model.StoreMachineStats
import com.kaucjomat.go.domain.repository.StoreStatsRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repozytorium statystyk sklepu korzystające z RPC `get_store_machine_stats`
 * w Supabase (z fallbackiem lokalnym na SampleStoreStats).
 */
class SupabaseStoreStatsRepository : StoreStatsRepository {

    override suspend fun loadStoreStats(machineId: Long?): Result<StoreMachineStats> {
        val fallbackId = machineId ?: SampleMachines.withDistancesFrom(null).firstOrNull()?.id ?: 4L
        val client = SupabaseClientProvider.client
            ?: return Result.success(SampleStoreStats.getForMachine(fallbackId))

        return runCatching {
            val params = buildJsonObject {
                if (machineId != null) {
                    put("p_machine_id", machineId)
                }
            }
            val dto = client.postgrest
                .rpc("get_store_machine_stats", params)
                .decodeAs<StoreMachineStatsDto>()
            dto.toDomain()
        }.recoverCatching {
            SampleStoreStats.getForMachine(fallbackId)
        }
    }
}
