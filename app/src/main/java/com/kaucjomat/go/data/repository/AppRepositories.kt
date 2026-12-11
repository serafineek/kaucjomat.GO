package com.kaucjomat.go.data.repository

import android.content.Context
import com.kaucjomat.go.domain.repository.AuthRepository
import com.kaucjomat.go.domain.repository.ContentReportRepository
import com.kaucjomat.go.domain.repository.DeviceTokenRepository
import com.kaucjomat.go.domain.repository.MachinePhotoRepository
import com.kaucjomat.go.domain.repository.MachineProposalRepository
import com.kaucjomat.go.domain.repository.MachineRepository
import com.kaucjomat.go.domain.repository.PackageReturnRepository
import com.kaucjomat.go.domain.repository.PhotoProposalRepository
import com.kaucjomat.go.domain.repository.ReportRepository
import com.kaucjomat.go.domain.repository.ReviewRepository
import com.kaucjomat.go.domain.repository.StoreAlertRepository
import com.kaucjomat.go.domain.repository.StoreApplicationRepository
import com.kaucjomat.go.domain.repository.StoreStatsRepository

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

    val machineProposalRepository: MachineProposalRepository by lazy {
        SupabaseMachineProposalRepository()
    }

    val packageReturnRepository: PackageReturnRepository by lazy {
        SupabasePackageReturnRepository()
    }

    val reportRepository: ReportRepository by lazy {
        SupabaseReportRepository()
    }

    val contentReportRepository: ContentReportRepository by lazy {
        SupabaseContentReportRepository()
    }

    val photoProposalRepository: PhotoProposalRepository by lazy {
        SupabasePhotoProposalRepository()
    }

    val reviewRepository: ReviewRepository by lazy {
        SupabaseReviewRepository()
    }

    val storeApplicationRepository: StoreApplicationRepository by lazy {
        SupabaseStoreApplicationRepository()
    }

    val storeAlertRepository: StoreAlertRepository by lazy {
        SupabaseStoreAlertRepository()
    }

    val deviceTokenRepository: DeviceTokenRepository by lazy {
        SupabaseDeviceTokenRepository()
    }

    val storeStatsRepository: StoreStatsRepository by lazy {
        SupabaseStoreStatsRepository()
    }

    fun photoRepository(context: Context): MachinePhotoRepository =
        SupabaseMachinePhotoRepository(context.applicationContext)
}
