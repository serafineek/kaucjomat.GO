package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.StoreOverflowNotifier
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.SupabaseOverflowNotifier
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.repository.ReportRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Wysyła zgłoszenie przepełnienia lub awarii przez RPC `submit_machine_report` w Supabase
 * oraz wyzwala Edge Function `notify-store-overflow` przy przepełnieniu (100%).
 */
class SupabaseReportRepository(
    private val overflowNotifier: StoreOverflowNotifier = SupabaseOverflowNotifier(),
) : ReportRepository {

    override suspend fun submitReport(
        machineId: Long,
        type: ReportType,
        note: String?,
    ): Result<Unit> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            SampleMachines.applyReport(machineId, type)
            if (type == ReportType.FULL) {
                runCatching { overflowNotifier.notifyOverflow(machineId, note) }
            }
            return Result.success(Unit)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_machine_id", machineId)
                put("p_type", type.dbValue)
                if (!note.isNullOrBlank()) {
                    put("p_note", note.trim())
                }
            }
            client.postgrest.rpc("submit_machine_report", params)
            AppRepositories.machineRepository.invalidateCache()
            if (type == ReportType.FULL) {
                runCatching { overflowNotifier.notifyOverflow(machineId, note) }
            }
            Unit
        }
    }
}
