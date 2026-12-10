package com.kaucjomat.go.domain.repository

enum class UgcTargetType(val dbValue: String) {
    REVIEW("review"),
    PHOTO("photo"),
}

/**
 * Kontrakt zgłaszania nieodpowiednich treści użytkowników (opinii i zdjęć) do moderacji — wymóg UGC Google Play.
 */
interface ContentReportRepository {
    suspend fun reportContent(
        targetType: UgcTargetType,
        machineId: Long,
        reviewId: Long? = null,
        reason: String,
        details: String? = null,
    ): Result<Unit>
}
