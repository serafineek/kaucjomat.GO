package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.flow.Flow

/**
 * Dane formularza tworzenia lub edycji kaucjomatu przez administratora.
 */
data class MachineUpsertInput(
    val id: Long? = null,
    val code: String,
    val name: String,
    val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val status: MachineStatus = MachineStatus.WORKING,
    val fillPct: Int = 0,
    val openingHours: String = "06:00-22:00",
    val capacity: Int = 500,
    val photoUrl: String? = null,
)

/**
 * Kontrakt warstwy danych dla kaucjomatów (chmura Supabase + tryb zapasowy).
 */
interface MachineRepository {
    fun observeMachines(userLocation: UserLocation?): Flow<List<Machine>>

    suspend fun fetchMachines(userLocation: UserLocation?): Result<List<Machine>>

    suspend fun getMachineById(
        machineId: Long,
        userLocation: UserLocation? = null,
    ): Machine? = null

    suspend fun getMachinesByIds(
        machineIds: Set<Long>,
        userLocation: UserLocation? = null,
    ): List<Machine> = emptyList()

    suspend fun fetchStoreOwnedMachines(
        ownerUserId: String?,
        isAdmin: Boolean = false,
    ): List<Machine> = emptyList()

    suspend fun searchRemoteMachines(
        query: String,
        userLocation: UserLocation? = null,
    ): List<Machine> = emptyList()

    fun invalidateCache() {}

    suspend fun upsertMachine(input: MachineUpsertInput): Result<Machine>

    suspend fun deleteMachine(machineId: Long): Result<Unit>

    suspend fun markMachineEmptied(machineId: Long): Result<Machine>
}
