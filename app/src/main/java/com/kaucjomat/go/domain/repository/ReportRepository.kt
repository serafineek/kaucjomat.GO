package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.ReportType

/**
 * Kontrakt wysyłania zgłoszeń przepełnienia i awarii kaucjomatów.
 */
interface ReportRepository {
    suspend fun submitReport(
        machineId: Long,
        type: ReportType,
        note: String? = null,
    ): Result<Unit>
}
