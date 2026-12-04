package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.StoreApplication
import kotlinx.coroutines.flow.Flow

/**
 * Kontrakt obsługi wniosków sklepów o dostęp do statystyk kaucjomatów.
 */
interface StoreApplicationRepository {
    fun observeMyApplications(): Flow<List<StoreApplication>>

    fun observeAllApplications(): Flow<List<StoreApplication>>

    suspend fun submitApplication(
        machineId: Long,
        storeName: String,
        nip: String,
    ): Result<StoreApplication>

    suspend fun reviewApplication(
        applicationId: Long,
        approved: Boolean,
    ): Result<StoreApplication>
}
