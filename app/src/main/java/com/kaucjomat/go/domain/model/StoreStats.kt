package com.kaucjomat.go.domain.model

/**
 * Słupek obłożenia kaucjomatu w wybranym przedziale godzinowym.
 */
data class HourlyBucket(
    val hourLabel: String,
    val itemsCount: Int,
    val isPeak: Boolean = false,
)

/**
 * Zbiorcze statystyki KPI oraz rozkład godzin szczytu dla przypisanego kaucjomatu sklepu.
 */
data class StoreMachineStats(
    val machineId: Long,
    val todayCount: Int,
    val monthCount: Int,
    val avgEmptyingMinutes: Int,
    val hourlyBuckets: List<HourlyBucket>,
) {
    val peakHourLabel: String?
        get() = hourlyBuckets.maxByOrNull { it.itemsCount }?.takeIf { it.itemsCount > 0 }?.hourLabel
}
