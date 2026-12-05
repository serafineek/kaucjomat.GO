package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.StoreMachineStats

/**
 * Kontrakt pobierania statystyk KPI oraz obłożenia godzinowego dla panelu sklepu.
 */
interface StoreStatsRepository {
    suspend fun loadStoreStats(machineId: Long? = null): Result<StoreMachineStats>
}
