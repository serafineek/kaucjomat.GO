package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.MachineProposal
import kotlinx.coroutines.flow.Flow

/**
 * Kontrakt obsługi propozycji brakujących kaucjomatów zgłaszanych przez użytkowników.
 */
interface MachineProposalRepository {
    fun observeAllProposals(): Flow<List<MachineProposal>>

    suspend fun submitProposal(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        openingHours: String = "06:00-22:00",
        note: String? = null,
        photoUrl: String? = null,
    ): Result<MachineProposal>

    suspend fun reviewProposal(
        proposalId: Long,
        approved: Boolean,
    ): Result<MachineProposal>
}
