package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachineProposals
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.MachineProposalDto
import com.kaucjomat.go.data.remote.dto.NewMachineProposalRequest
import com.kaucjomat.go.domain.model.MachineProposal
import com.kaucjomat.go.domain.repository.MachineProposalRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val DUPLICATE_PROPOSAL_RADIUS_METERS = 60

/**
 * Repozytorium zgłoszeń nowych kaucjomatów (Supabase Postgrest + fallback demo).
 */
class SupabaseMachineProposalRepository : MachineProposalRepository {

    private val refreshTrigger = MutableStateFlow(0L)

    override fun observeAllProposals(): Flow<List<MachineProposal>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleMachineProposals.observeAll())
            return@flow
        }

        refreshTrigger.collect {
            val remote = runCatching {
                client.postgrest.from("machine_proposals")
                    .select {
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<MachineProposalDto>()
                    .map { it.toDomain() }
            }.getOrNull()

            emit(remote ?: SampleMachineProposals.currentAll())
        }
    }

    override suspend fun submitProposal(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        note: String?,
        photoUrl: String?,
    ): Result<MachineProposal> {
        val cleanStore = storeName.trim()
        val cleanAddress = address.trim()
        if (cleanStore.isBlank() || cleanAddress.isBlank()) {
            return Result.failure(IllegalArgumentException("Podaj nazwę sklepu oraz dokładny adres."))
        }
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Podaj poprawne współrzędne GPS."))
        }

        val duplicate = SampleMachines.withDistancesFrom(null).firstOrNull { existing ->
            distanceMetersBetween(existing.latitude, existing.longitude, latitude, longitude) <
                DUPLICATE_PROPOSAL_RADIUS_METERS
        }
        if (duplicate != null) {
            return Result.failure(
                IllegalStateException("W tym miejscu istnieje już na mapie ${duplicate.name} (${duplicate.address})."),
            )
        }

        val client = SupabaseClientProvider.client
        val userId = client?.auth?.currentUserOrNull()?.id
        if (client == null || userId == null) {
            return Result.success(
                SampleMachineProposals.add(cleanStore, cleanAddress, latitude, longitude, openingHours, note, photoUrl),
            )
        }

        return runCatching {
            val inserted = client.postgrest.from("machine_proposals")
                .insert(
                    NewMachineProposalRequest(
                        userId = userId,
                        storeName = cleanStore,
                        address = cleanAddress,
                        latitude = latitude,
                        longitude = longitude,
                        openingHours = openingHours.trim().ifBlank { "06:00-22:00" },
                        note = note?.trim()?.takeIf { it.isNotBlank() },
                        photoUrl = photoUrl?.trim()?.takeIf { it.isNotBlank() },
                    ),
                ) {
                    select()
                }
                .decodeSingle<MachineProposalDto>()
            refreshTrigger.update { it + 1 }
            inserted.toDomain()
        }
    }

    override suspend fun reviewProposal(
        proposalId: Long,
        approved: Boolean,
    ): Result<MachineProposal> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val updated = SampleMachineProposals.review(proposalId, approved)
                ?: return Result.failure(IllegalArgumentException("Nie znaleziono zgłoszenia o id $proposalId."))
            return Result.success(updated)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_proposal_id", proposalId)
                put("p_approved", approved)
            }
            val updated = client.postgrest
                .rpc("review_machine_proposal", params)
                .decodeAs<MachineProposalDto>()
            refreshTrigger.update { it + 1 }
            updated.toDomain()
        }
    }
}
