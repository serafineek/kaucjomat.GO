package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.UserMonthlyReturnStat
import com.kaucjomat.go.domain.model.UserReturnStats
import com.kaucjomat.go.domain.model.UserTopMachineStat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserMonthlyReturnStatDto(
    @SerialName("month_key") val monthKey: String = "",
    @SerialName("month_number") val monthNumber: Int = 1,
    @SerialName("items_count") val itemsCount: Int = 0,
) {
    fun toDomain(): UserMonthlyReturnStat = UserMonthlyReturnStat(
        monthKey = monthKey,
        monthShortLabel = polishShortMonthName(monthNumber),
        itemsCount = itemsCount.coerceAtLeast(0),
    )
}

@Serializable
data class UserTopMachineStatDto(
    @SerialName("machine_id") val machineId: Long,
    @SerialName("machine_name") val machineName: String = "",
    @SerialName("store_name") val storeName: String = "",
    val address: String = "",
    @SerialName("visits_count") val visitsCount: Int = 0,
    @SerialName("items_count") val itemsCount: Int = 0,
) {
    fun toDomain(): UserTopMachineStat = UserTopMachineStat(
        machineId = machineId,
        machineName = machineName.ifBlank { "Kaucjomat #$machineId" },
        storeName = storeName.ifBlank { machineName.ifBlank { "Kaucjomat #$machineId" } },
        address = address,
        visitsCount = visitsCount.coerceAtLeast(0),
        itemsCount = itemsCount.coerceAtLeast(0),
    )
}

@Serializable
data class UserReturnStatsDto(
    @SerialName("total_items") val totalItems: Int = 0,
    @SerialName("current_month_items") val currentMonthItems: Int = 0,
    @SerialName("monthly_history") val monthlyHistory: List<UserMonthlyReturnStatDto> = emptyList(),
    @SerialName("top_machine") val topMachine: UserTopMachineStatDto? = null,
) {
    fun toDomain(): UserReturnStats = UserReturnStats(
        totalItems = totalItems.coerceAtLeast(0),
        currentMonthItems = currentMonthItems.coerceAtLeast(0),
        monthlyHistory = monthlyHistory.map { it.toDomain() },
        topMachine = topMachine?.toDomain(),
    )
}

internal fun polishShortMonthName(monthNumber: Int): String = when (monthNumber) {
    1 -> "Sty"
    2 -> "Lut"
    3 -> "Mar"
    4 -> "Kwi"
    5 -> "Maj"
    6 -> "Cze"
    7 -> "Lip"
    8 -> "Sie"
    9 -> "Wrz"
    10 -> "Paź"
    11 -> "Lis"
    12 -> "Gru"
    else -> "—"
}
