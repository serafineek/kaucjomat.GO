package com.kaucjomat.go.data.repository

import android.content.Context
import com.kaucjomat.go.domain.repository.MachinePhotoRepository
import com.kaucjomat.go.domain.repository.MachineRepository
import com.kaucjomat.go.domain.repository.ReportRepository

/**
 * Lekki kontener współdzielonych repozytoriów aplikacji.
 */
object AppRepositories {
    val machineRepository: MachineRepository by lazy {
        SupabaseMachineRepository()
    }

    val reportRepository: ReportRepository by lazy {
        SupabaseReportRepository()
    }

    fun photoRepository(context: Context): MachinePhotoRepository =
        SupabaseMachinePhotoRepository(context.applicationContext)
}
