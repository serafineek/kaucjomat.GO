package com.kaucjomat.go.data.repository

import com.kaucjomat.go.domain.repository.MachineRepository

/**
 * Lekki kontener współdzielonych repozytoriów aplikacji.
 */
object AppRepositories {
    val machineRepository: MachineRepository by lazy {
        SupabaseMachineRepository()
    }
}
