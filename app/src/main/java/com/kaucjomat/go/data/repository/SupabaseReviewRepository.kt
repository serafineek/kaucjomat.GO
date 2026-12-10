package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleReviews
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.NewReviewRequest
import com.kaucjomat.go.data.remote.dto.ReviewDto
import com.kaucjomat.go.domain.model.MachineReview
import com.kaucjomat.go.domain.repository.ReviewRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

/**
 * Repozytorium opinii korzystające z Supabase Postgrest (z natychmiastowym odświeżaniem po dodaniu opinii
 * oraz wymuszonym `user_id` dla triggera anty-spamowego).
 */
class SupabaseReviewRepository : ReviewRepository {

    private val refreshTrigger = MutableStateFlow(0L)

    override fun observeReviews(machineId: Long): Flow<List<MachineReview>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleReviews.observeForMachine(machineId))
            return@flow
        }

        refreshTrigger.collect {
            val remoteReviews = try {
                client.postgrest.from("reviews")
                    .select {
                        filter { eq("machine_id", machineId) }
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<ReviewDto>()
                    .map { it.toDomain() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            emit(remoteReviews)
        }
    }

    override suspend fun addReview(
        machineId: Long,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit> {
        val cleanAuthor = authorName.trim().ifBlank { "Użytkownik" }.take(80)
        val cleanComment = comment.trim().ifEmpty {
            "Automat działa sprawnie, szybki zwrot kaucji."
        }.take(1000)

        val client = SupabaseClientProvider.client
        if (client == null) {
            SampleReviews.addReview(machineId, cleanAuthor, rating, cleanComment)
            return Result.success(Unit)
        }

        val userId = client.auth.currentUserOrNull()?.id
            ?: return Result.failure(IllegalStateException("Zaloguj się, aby dodać opinię."))

        return runCatching {
            client.postgrest.from("reviews").insert(
                NewReviewRequest(
                    machineId = machineId,
                    userId = userId,
                    authorName = cleanAuthor,
                    rating = rating.coerceIn(1, 5),
                    comment = cleanComment,
                ),
            )
            refreshTrigger.update { it + 1L }
            AppRepositories.machineRepository.invalidateCache()
        }
    }
}
