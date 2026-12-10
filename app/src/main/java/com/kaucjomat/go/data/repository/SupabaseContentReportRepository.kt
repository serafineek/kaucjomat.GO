package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.domain.repository.ContentReportRepository
import com.kaucjomat.go.domain.repository.UgcTargetType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Wysyła zgłoszenia moderacyjne (UGC) przez bezpieczne RPC `report_ugc_content` w Supabase.
 */
class SupabaseContentReportRepository : ContentReportRepository {

    override suspend fun reportContent(
        targetType: UgcTargetType,
        machineId: Long,
        reviewId: Long?,
        reason: String,
        details: String?,
    ): Result<Unit> {
        val cleanReason = reason.trim().ifBlank { "Treść nieodpowiednia" }.take(120)
        val cleanDetails = details?.trim()?.takeIf { it.isNotBlank() }?.take(500)

        val client = SupabaseClientProvider.client
            ?: return Result.success(Unit)

        if (client.auth.currentUserOrNull() == null) {
            return Result.failure(IllegalStateException("Zaloguj się, aby zgłosić nieodpowiednią treść."))
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_target_type", targetType.dbValue)
                put("p_machine_id", machineId)
                if (reviewId != null) {
                    put("p_review_id", reviewId)
                }
                put("p_reason", cleanReason)
                if (cleanDetails != null) {
                    put("p_details", cleanDetails)
                }
            }
            client.postgrest.rpc("report_ugc_content", params)
            Unit
        }
    }
}
