package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.domain.repository.PackageReturnRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Rejestruje oddane opakowania przez RPC `record_package_return` w Supabase
 * (z fallbackiem lokalnym na SampleMachines).
 */
class SupabasePackageReturnRepository : PackageReturnRepository {

    override suspend fun recordPackageReturn(
        machineId: Long,
        itemsCount: Int,
    ): Result<Int> {
        if (itemsCount !in 1..100) {
            return Result.failure(IllegalArgumentException("Podaj liczbę opakowań od 1 do 100."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            val next = SampleMachines.recordPackageReturn(machineId, itemsCount)
            AppRepositories.authRepository.addReturnedItems(itemsCount)
            return Result.success(next)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_machine_id", machineId)
                put("p_items_count", itemsCount)
            }
            val nextFill = client.postgrest.rpc("record_package_return", params).decodeAs<Int>()
            AppRepositories.authRepository.addReturnedItems(itemsCount)
            AppRepositories.machineRepository.invalidateCache()
            nextFill
        }
    }
}
