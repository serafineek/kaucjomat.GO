package com.kaucjomat.go.data.repository

import android.content.Context
import com.kaucjomat.go.domain.repository.MachinePhotoRepository
import com.kaucjomat.go.domain.repository.MachineRepository

/**
 * Lekki kontener współdzielonych repozytoriów aplikacji.
 */
object AppRepositories {
    val machineRepository: MachineRepository by lazy {
        SupabaseMachineRepository()
    }

    fun photoRepository(context: Context): MachinePhotoRepository =
        SupabaseMachinePhotoRepository(context.applicationContext)
}
