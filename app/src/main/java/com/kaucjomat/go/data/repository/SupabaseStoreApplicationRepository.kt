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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Repozytorium wniosków sklepów korzystające z Supabase Postgrest (z fallbackiem lokalnym).
 */
class SupabaseStoreApplicationRepository : StoreApplicationRepository {

    override fun observeMyApplications(): Flow<List<StoreApplication>> = flow {
        val client = SupabaseClientProvider.client
        val userId = client?.auth?.currentUserOrNull()?.id
        if (client == null || userId == null) {
            emitAll(SampleStoreApplications.observeAll())
            return@flow
        }

        val remote = runCatching {
            client.postgrest.from("store_applications")
                .select {
                    filter { eq("user_id", userId) }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<StoreApplicationDto>()
                .map { it.toDomain() }
        }.getOrNull()

        if (remote != null) {
            emit(remote)
        } else {
            emitAll(SampleStoreApplications.observeAll())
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
            inserted.toDomain()
        }
    }
}
