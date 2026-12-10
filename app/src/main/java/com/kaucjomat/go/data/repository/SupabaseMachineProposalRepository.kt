package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachineProposals
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.MachineDto
import com.kaucjomat.go.data.remote.dto.MachineProposalDto
import com.kaucjomat.go.data.remote.dto.NewMachineProposalRequest
import com.kaucjomat.go.domain.model.MachineProposal
import com.kaucjomat.go.domain.repository.MachineProposalRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val DUPLICATE_PROPOSAL_RADIUS_METERS = 60

/**
 * Repozytorium zgłoszeń nowych kaucjomatów (Supabase Postgrest + sprawdzanie duplikatów w bazie na żywo).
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
            val remote = try {
                client.postgrest.from("machine_proposals")
                    .select {
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<MachineProposalDto>()
                    .map { it.toDomain() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            emit(remote)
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
        if (cleanStore.length < 2 || cleanAddress.length < 3) {
            return Result.failure(IllegalArgumentException("Podaj nazwę sklepu oraz dokładny adres."))
        }
        if (!latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            return Result.failure(IllegalArgumentException("Podaj poprawne współrzędne GPS."))
        }
        val cleanPhotoUrl = photoUrl?.trim()?.takeIf { it.isNotBlank() }
        if (cleanPhotoUrl != null && (!cleanPhotoUrl.startsWith("https://") || cleanPhotoUrl.contains("key="))) {
            return Result.failure(IllegalArgumentException("Nieprawidłowy adres URL zdjęcia."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            val duplicate = withContext(Dispatchers.IO) {
                SampleMachines.withDistancesFrom(null).firstOrNull { existing ->
                    distanceMetersBetween(existing.latitude, existing.longitude, latitude, longitude) <
                        DUPLICATE_PROPOSAL_RADIUS_METERS
                }
            }
            if (duplicate != null) {
                return Result.failure(
                    IllegalStateException("W tym miejscu istnieje już na mapie ${duplicate.name} (${duplicate.address})."),
                )
            }
            return Result.success(
                SampleMachineProposals.add(cleanStore, cleanAddress, latitude, longitude, openingHours, note, cleanPhotoUrl),
            )
        }

        val userId = client.auth.currentUserOrNull()?.id
            ?: return Result.failure(IllegalStateException("Zaloguj się, aby zgłosić nowy kaucjomat."))

        // Sprawdzenie duplikatów w aktualnej bazie Supabase (PostGIS) zamiast w statycznym pliku JSON
        val nearbyDuplicate = runCatching {
            val params = buildJsonObject {
                put("user_lat", latitude)
                put("user_lng", longitude)
                put("max_distance_meters", 1_000)
                put("max_results", 10)
            }
            client.postgrest.rpc("get_machines_nearby_fast", params)
                .decodeList<MachineDto>()
                .map { it.toDomain() }
                .firstOrNull { existing ->
                    distanceMetersBetween(existing.latitude, existing.longitude, latitude, longitude) <
                        DUPLICATE_PROPOSAL_RADIUS_METERS
                }
        }.getOrNull()

        if (nearbyDuplicate != null) {
            return Result.failure(
                IllegalStateException("W tym miejscu istnieje już na mapie ${nearbyDuplicate.name} (${nearbyDuplicate.address})."),
            )
        }

        return runCatching {
            val inserted = client.postgrest.from("machine_proposals")
                .insert(
                    NewMachineProposalRequest(
                        userId = userId,
                        storeName = cleanStore.take(120),
                        address = cleanAddress.take(200),
                        latitude = latitude,
                        longitude = longitude,
                        openingHours = openingHours.trim().ifBlank { "06:00-22:00" }.take(60),
                        note = note?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                        photoUrl = cleanPhotoUrl,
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
            if (approved) {
                AppRepositories.machineRepository.invalidateCache()
            }
            updated.toDomain()
        }
    }
}
