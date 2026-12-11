package com.kaucjomat.go.domain.model

data class UserMonthlyReturnStat(
    val monthKey: String,
    val monthShortLabel: String,
    val itemsCount: Int,
)

data class UserTopMachineStat(
    val machineId: Long,
    val machineName: String,
    val storeName: String,
    val address: String,
    val visitsCount: Int,
    val itemsCount: Int,
)

/**
 * Osobiste statystyki oddanych opakowań użytkownika (charakter wyłącznie informacyjno-statystyczny).
 */
data class UserReturnStats(
    val totalItems: Int = 0,
    val currentMonthItems: Int = 0,
    val monthlyHistory: List<UserMonthlyReturnStat> = emptyList(),
    val topMachine: UserTopMachineStat? = null,
)
