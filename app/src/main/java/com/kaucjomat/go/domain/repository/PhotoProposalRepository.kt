package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.PhotoProposal
import kotlinx.coroutines.flow.Flow

/**
 * Zarządzanie propozycjami zdjęć kaucjomatów (kolejka moderacji administratora).
 */
interface PhotoProposalRepository {
    suspend fun submitPhotoProposal(machineId: Long, photoUrl: String): Result<Long>

    fun observeAllPhotoProposals(): Flow<List<PhotoProposal>>

    suspend fun refreshPhotoProposals()

    suspend fun reviewPhotoProposal(proposalId: Long, approved: Boolean): Result<Unit>
}
