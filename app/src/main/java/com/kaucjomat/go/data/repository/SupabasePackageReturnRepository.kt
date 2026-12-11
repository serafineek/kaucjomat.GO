package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.UserReturnStatsDto
import com.kaucjomat.go.data.remote.dto.polishShortMonthName
import com.kaucjomat.go.domain.model.UserMonthlyReturnStat
import com.kaucjomat.go.domain.model.UserReturnStats
import com.kaucjomat.go.domain.model.UserTopMachineStat
import com.kaucjomat.go.domain.repository.PackageReturnRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.YearMonth

/**
 * Rejestruje oddane opakowania przez RPC `record_package_return` w Supabase
 * oraz pobiera osobiste statystyki zwrotów przez `get_my_return_stats`.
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

    override suspend fun loadMyReturnStats(): Result<UserReturnStats> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val currentSession = AppRepositories.authRepository.session.value
            val nowMonth = YearMonth.now()
            val months = (5 downTo 0).map { offset ->
                val ym = nowMonth.minusMonths(offset.toLong())
                UserMonthlyReturnStat(
                    monthKey = ym.toString(),
                    monthShortLabel = polishShortMonthName(ym.monthValue),
                    itemsCount = if (offset == 0) currentSession.returnedCount else 0,
                )
            }
            val sampleMachine = SampleMachines.withDistancesFrom(null).firstOrNull()
            return Result.success(
                UserReturnStats(
                    totalItems = currentSession.returnedCount,
                    currentMonthItems = currentSession.returnedCount,
                    monthlyHistory = months,
                    topMachine = if (currentSession.returnedCount > 0 && sampleMachine != null) {
                        UserTopMachineStat(
                            machineId = sampleMachine.id,
                            machineName = sampleMachine.name,
                            storeName = sampleMachine.storeName,
                            address = sampleMachine.address,
                            visitsCount = 1,
                            itemsCount = currentSession.returnedCount,
                        )
                    } else {
                        null
                    },
                ),
            )
        }

        return runCatching {
            client.postgrest
                .rpc("get_my_return_stats")
                .decodeAs<UserReturnStatsDto>()
                .toDomain()
        }
    }
}
