package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.AdminPhotoProposalDto
import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.PhotoProposal
import com.kaucjomat.go.domain.repository.PhotoProposalRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repozytorium propozycji zdjęć kaucjomatów z akceptacją po stronie Panelu Administratora.
 */
class SupabasePhotoProposalRepository : PhotoProposalRepository {

    private val refreshTrigger = MutableStateFlow(0L)
    private val localDemoProposals = MutableStateFlow<List<PhotoProposal>>(emptyList())

    override suspend fun submitPhotoProposal(
        machineId: Long,
        photoUrl: String,
    ): Result<Long> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            var createdId = 1L
            localDemoProposals.update { current ->
                createdId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
                listOf(
                    PhotoProposal(
                        id = createdId,
                        machineId = machineId,
                        machineName = "Kaucjomat #$machineId",
                        machineAddress = "Tryb demo",
                        proposedPhotoUrl = photoUrl,
                        submitterName = "Użytkownik",
                        status = ApplicationStatus.PENDING,
                    ),
                ) + current
            }
            return Result.success(createdId)
        }

        if (client.auth.currentUserOrNull() == null) {
            return Result.failure(IllegalStateException("Zaloguj się, aby zaproponować zdjęcie kaucjomatu."))
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_machine_id", machineId)
                put("p_photo_url", photoUrl)
            }
            val proposalId = client.postgrest
                .rpc("submit_machine_photo_proposal", params)
                .decodeAs<Long>()
            refreshTrigger.update { it + 1 }
            proposalId
        }
    }

    override fun observeAllPhotoProposals(): Flow<List<PhotoProposal>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(localDemoProposals)
            return@flow
        }

        refreshTrigger.collect {
            val remote = try {
                client.postgrest
                    .rpc("get_admin_photo_proposals", buildJsonObject {})
                    .decodeList<AdminPhotoProposalDto>()
                    .map { it.toDomain() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            emit(remote)
        }
    }

    override suspend fun refreshPhotoProposals() {
        refreshTrigger.update { it + 1 }
    }

    override suspend fun reviewPhotoProposal(
        proposalId: Long,
        approved: Boolean,
    ): Result<Unit> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val nextStatus = if (approved) ApplicationStatus.APPROVED else ApplicationStatus.REJECTED
            localDemoProposals.update { current ->
                current.map { item ->
                    if (item.id == proposalId) item.copy(status = nextStatus) else item
                }
            }
            return Result.success(Unit)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_proposal_id", proposalId)
                put("p_approved", approved)
            }
            client.postgrest.rpc("review_machine_photo_proposal", params)
            refreshTrigger.update { it + 1 }
            if (approved) {
                AppRepositories.machineRepository.invalidateCache()
            }
            Unit
        }
    }
}
