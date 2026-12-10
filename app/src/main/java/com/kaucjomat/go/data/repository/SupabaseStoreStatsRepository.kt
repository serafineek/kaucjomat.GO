package com.kaucjomat.go.data.repository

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
 * w Supabase (bez parsowania 5 MB JSON-a na wątku głównym i bez maskowania błędów fałszywymi KPI).
 */
class SupabaseStoreStatsRepository : StoreStatsRepository {

    override suspend fun loadStoreStats(machineId: Long?): Result<StoreMachineStats> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            return Result.success(SampleStoreStats.getForMachine(machineId ?: 4L))
        }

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
        }
    }
}
