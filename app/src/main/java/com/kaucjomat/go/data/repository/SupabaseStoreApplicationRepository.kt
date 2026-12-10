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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repozytorium wniosków sklepów korzystające z Supabase Postgrest
 * (brak wstrzykiwania fałszywych danych demo w produkcji + pełna walidacja polskiego NIP).
 */
class SupabaseStoreApplicationRepository : StoreApplicationRepository {

    private val refreshTrigger = MutableStateFlow(0L)

    override fun observeMyApplications(): Flow<List<StoreApplication>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleStoreApplications.observeAll())
            return@flow
        }
        val userId = client.auth.currentUserOrNull()?.id
        if (userId == null) {
            emit(emptyList())
            return@flow
        }

        refreshTrigger.collect {
            val remote = try {
                client.postgrest.from("store_applications")
                    .select {
                        filter { eq("user_id", userId) }
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<StoreApplicationDto>()
                    .map { it.toDomain() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            emit(remote)
        }
    }

    override fun observeAllApplications(): Flow<List<StoreApplication>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(SampleStoreApplications.observeAll())
            return@flow
        }

        refreshTrigger.collect {
            val remote = try {
                client.postgrest.from("store_applications")
                    .select {
                        order(column = "created_at", order = Order.DESCENDING)
                    }
                    .decodeList<StoreApplicationDto>()
                    .map { it.toDomain() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            emit(remote)
        }
    }

    override suspend fun submitApplication(
        machineId: Long,
        storeName: String,
        nip: String,
    ): Result<StoreApplication> {
        val cleanName = storeName.trim()
        val cleanNip = nip.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Podaj pełną nazwę sklepu (min. 2 znaki)."))
        }
        if (!isValidPolishNip(cleanNip)) {
            return Result.failure(IllegalArgumentException("Podaj poprawny 10-cyfrowy numer NIP."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            return Result.success(SampleStoreApplications.add(machineId, cleanName, cleanNip))
        }

        val userId = client.auth.currentUserOrNull()?.id
            ?: return Result.failure(IllegalStateException("Zaloguj się, aby złożyć wniosek sklepu."))

        return runCatching {
            val inserted = client.postgrest.from("store_applications")
                .insert(
                    NewStoreApplicationRequest(
                        userId = userId,
                        machineId = machineId,
                        storeName = cleanName.take(120),
                        nip = cleanNip.replace(Regex("[^0-9-]"), ""),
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
            AppRepositories.machineRepository.invalidateCache()
            updated.toDomain()
        }
    }

    companion object {
        fun isValidPolishNip(rawNip: String): Boolean {
            val digits = rawNip.replace("-", "").replace(" ", "")
            if (digits.length != 10 || !digits.all { it.isDigit() }) return false
            val weights = intArrayOf(6, 5, 7, 2, 3, 4, 5, 6, 7)
            var sum = 0
            for (i in 0 until 9) {
                sum += (digits[i] - '0') * weights[i]
            }
            val check = sum % 11
            return check != 10 && check == (digits[9] - '0')
        }
    }
}
