package com.kaucjomat.go.data.repository

import android.content.Context
import com.kaucjomat.go.domain.repository.AuthRepository
import com.kaucjomat.go.domain.repository.MachinePhotoRepository
import com.kaucjomat.go.domain.repository.MachineRepository
import com.kaucjomat.go.domain.repository.ReportRepository
import com.kaucjomat.go.domain.repository.ReviewRepository

/**
 * Lekki kontener współdzielonych repozytoriów aplikacji.
 */
object AppRepositories {
    val authRepository: AuthRepository by lazy {
        SupabaseAuthRepository()
    }

    val machineRepository: MachineRepository by lazy {
        SupabaseMachineRepository()
    }

    val reportRepository: ReportRepository by lazy {
        SupabaseReportRepository()
    }

    val reviewRepository: ReviewRepository by lazy {
        SupabaseReviewRepository()
    }

    fun photoRepository(context: Context): MachinePhotoRepository =
        SupabaseMachinePhotoRepository(context.applicationContext)
}
