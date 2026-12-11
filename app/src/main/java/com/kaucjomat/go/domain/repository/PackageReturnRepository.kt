package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.UserReturnStats

/**
 * Kontrakt rejestrowania zwrotów opakowań oraz pobierania osobistych statystyk użytkownika.
 */
interface PackageReturnRepository {
    suspend fun recordPackageReturn(
        machineId: Long,
        itemsCount: Int,
    ): Result<Int>

    suspend fun loadMyReturnStats(): Result<UserReturnStats> =
        Result.success(UserReturnStats())
}
