package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.MachineReview
import kotlinx.coroutines.flow.Flow

/**
 * Kontrakt pobierania i publikowania ocen oraz komentarzy do kaucjomatów.
 */
interface ReviewRepository {
    fun observeReviews(machineId: Long): Flow<List<MachineReview>>

    suspend fun addReview(
        machineId: Long,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit>
}
