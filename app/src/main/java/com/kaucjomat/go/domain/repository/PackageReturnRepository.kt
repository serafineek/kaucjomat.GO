package com.kaucjomat.go.domain.repository

/**
 * Kontrakt rejestrowania zwrotów opakowań przez użytkowników do szacowania zapełnienia.
 */
interface PackageReturnRepository {
    suspend fun recordPackageReturn(
        machineId: Long,
        itemsCount: Int,
    ): Result<Int>
}
