package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleStoreApplications
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.NewStoreApplicationRequest
import com.kaucjomat.go.data.remote.dto.StoreApplicationDto
import com.kaucjomat.go.domain.model.StoreApplication
import com.kaucjomat.go.domain.repository.StoreApplicationRepository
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

/**
 * Repozytorium wniosków sklepów korzystające z Supabase Postgrest (z fallbackiem lokalnym).
 */
class SupabaseStoreApplicationRepository : StoreApplicationRepository {

    private val refreshTrigger = MutableStateFlow(0L)

    override fun observeMyApplications(): Flow<List<StoreApplication>> = flow {
        val client = SupabaseClientProvider.client
        val userId = client?.auth?.currentUserOrNull()?.id
        if (client == null || userId == null) {
            emitAll(SampleStoreApplications.observeAll())
            return@flow
        }

        refreshTrigger.collect {
            val remote = runCatching {
                client.postgrest.from("store_applications")
                    .select {
                        filter { eq("user_id", userId) }
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<StoreApplicationDto>()
                    .map { it.toDomain() }
            }.getOrNull()

            emit(remote ?: SampleStoreApplications.currentAll())
        }
    }

    override fun observeAllApplications(): Flow<List<StoreApplication>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleStoreApplications.observeAll())
            return@flow
        }

        refreshTrigger.collect {
            val remote = runCatching {
                client.postgrest.from("store_applications")
                    .select {
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<StoreApplicationDto>()
                    .map { it.toDomain() }
            }.getOrNull()

            emit(remote ?: SampleStoreApplications.currentAll())
        }
    }

    override suspend fun submitApplication(
        machineId: Long,
        storeName: String,
        nip: String,
    ): Result<StoreApplication> {
        val cleanName = storeName.trim()
        val cleanNip = nip.trim()
        if (cleanName.isBlank() || cleanNip.replace("-", "").length < 10) {
            return Result.failure(IllegalArgumentException("Podaj pełną nazwę sklepu oraz poprawny 10-cyfrowy NIP."))
        }

        val client = SupabaseClientProvider.client
        val userId = client?.auth?.currentUserOrNull()?.id
        if (client == null || userId == null) {
            return Result.success(SampleStoreApplications.add(machineId, cleanName, cleanNip))
        }

        return runCatching {
            val inserted = client.postgrest.from("store_applications")
                .insert(
                    NewStoreApplicationRequest(
                        userId = userId,
                        machineId = machineId,
                        storeName = cleanName,
                        nip = cleanNip,
                    ),
                ) {
                    select()
                }
                .decodeSingle<StoreApplicationDto>()
            refreshTrigger.update { it + 1 }
            inserted.toDomain()
        }
    }

    override suspend fun reviewApplication(
        applicationId: Long,
        approved: Boolean,
    ): Result<StoreApplication> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val updated = SampleStoreApplications.reviewApplication(applicationId, approved)
                ?: return Result.failure(IllegalArgumentException("Nie znaleziono wniosku o id $applicationId."))
            return Result.success(updated)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_application_id", applicationId)
                put("p_approved", approved)
            }
            val updated = client.postgrest
                .rpc("review_store_application", params)
                .decodeAs<StoreApplicationDto>()
            refreshTrigger.update { it + 1 }
            updated.toDomain()
        }
    }
}
