package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleReviews
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.NewReviewRequest
import com.kaucjomat.go.data.remote.dto.ReviewDto
import com.kaucjomat.go.domain.model.MachineReview
import com.kaucjomat.go.domain.repository.ReviewRepository
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Repozytorium opinii korzystające z Supabase Postgrest (z fallbackiem na SampleReviews).
 */
class SupabaseReviewRepository : ReviewRepository {

    override fun observeReviews(machineId: Long): Flow<List<MachineReview>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleReviews.observeForMachine(machineId))
            return@flow
        }

        val remoteReviews = runCatching {
            client.postgrest.from("reviews")
                .select {
                    filter { eq("machine_id", machineId) }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<ReviewDto>()
                .map { it.toDomain() }
        }.getOrNull()

        if (remoteReviews != null) {
            emit(remoteReviews)
        } else {
            emitAll(SampleReviews.observeForMachine(machineId))
        }
    }

    override suspend fun addReview(
        machineId: Long,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit> {
        val cleanComment = comment.trim().ifEmpty {
            "Automat działa sprawnie, szybki zwrot kaucji."
        }
        val client = SupabaseClientProvider.client
        if (client == null) {
            SampleReviews.addReview(machineId, authorName, rating, cleanComment)
            return Result.success(Unit)
        }

        return runCatching {
            client.postgrest.from("reviews").insert(
                NewReviewRequest(
                    machineId = machineId,
                    authorName = authorName,
                    rating = rating.coerceIn(1, 5),
                    comment = cleanComment,
                ),
            )
            Unit
        }
    }
}
