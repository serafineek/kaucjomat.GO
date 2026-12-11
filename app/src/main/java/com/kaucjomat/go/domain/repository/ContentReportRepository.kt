package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.ContentReport
import com.kaucjomat.go.domain.model.ModerationAction
import kotlinx.coroutines.flow.Flow

enum class UgcTargetType(val dbValue: String) {
    REVIEW("review"),
    PHOTO("photo"),
}

/**
 * Kontrakt zgłaszania i moderacji nieodpowiednich treści użytkowników (opinii i zdjęć) - wymóg UGC Google Play.
 */
interface ContentReportRepository {
    suspend fun reportContent(
        targetType: UgcTargetType,
        machineId: Long,
        reviewId: Long? = null,
        reason: String,
        details: String? = null,
    ): Result<Unit>

    fun observeAllReports(): Flow<List<ContentReport>>

    suspend fun refreshReports()

    suspend fun resolveReport(
        reportId: Long,
        action: ModerationAction,
    ): Result<Unit>
}
