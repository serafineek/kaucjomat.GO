package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.flow.Flow

/**
 * Kontrakt warstwy danych dla kaucjomatów (chmura Supabase + tryb zapasowy).
 */
interface MachineRepository {
    fun observeMachines(userLocation: UserLocation?): Flow<List<Machine>>

    suspend fun fetchMachines(userLocation: UserLocation?): Result<List<Machine>>
}
