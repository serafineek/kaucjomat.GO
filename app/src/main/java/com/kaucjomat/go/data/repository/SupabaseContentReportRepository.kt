package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.AdminContentReportDto
import com.kaucjomat.go.domain.model.ContentReport
import com.kaucjomat.go.domain.model.ContentReportStatus
import com.kaucjomat.go.domain.model.ModerationAction
import com.kaucjomat.go.domain.repository.ContentReportRepository
import com.kaucjomat.go.domain.repository.UgcTargetType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Obsługuje zgłaszanie (UGC) oraz moderację opinii i zdjęć w Panelu Administratora przez RPC Supabase.
 */
class SupabaseContentReportRepository : ContentReportRepository {

    private val refreshTrigger = MutableStateFlow(0L)
    private val localDemoReports = MutableStateFlow<List<ContentReport>>(emptyList())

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
        if (client == null) {
            localDemoReports.update { current ->
                val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
                listOf(
                    ContentReport(
                        id = nextId,
                        targetType = targetType,
                        machineId = machineId,
                        machineName = "Kaucjomat #$machineId",
                        machineAddress = "Tryb demo",
                        reviewId = reviewId,
                        reason = cleanReason,
                        details = cleanDetails,
                        status = ContentReportStatus.PENDING,
                    ),
                ) + current
            }
            return Result.success(Unit)
        }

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
            refreshTrigger.update { it + 1 }
            Unit
        }
    }

    override fun observeAllReports(): Flow<List<ContentReport>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(localDemoReports)
            return@flow
        }

        refreshTrigger.collect {
            val remote = try {
                client.postgrest
                    .rpc("get_admin_content_reports", buildJsonObject {})
                    .decodeList<AdminContentReportDto>()
                    .map { it.toDomain() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
            emit(remote)
        }
    }

    override suspend fun refreshReports() {
        refreshTrigger.update { it + 1 }
    }

    override suspend fun resolveReport(
        reportId: Long,
        action: ModerationAction,
    ): Result<Unit> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val targetStatus = if (action == ModerationAction.REMOVE_CONTENT) {
                ContentReportStatus.REVIEWED
            } else {
                ContentReportStatus.DISMISSED
            }
            localDemoReports.update { current ->
                current.map { report ->
                    if (report.id == reportId) report.copy(status = targetStatus) else report
                }
            }
            return Result.success(Unit)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_report_id", reportId)
                put("p_action", action.dbValue)
            }
            client.postgrest.rpc("resolve_ugc_content_report", params)
            refreshTrigger.update { it + 1 }
            if (action == ModerationAction.REMOVE_CONTENT) {
                AppRepositories.machineRepository.invalidateCache()
            }
            Unit
        }
    }
}
