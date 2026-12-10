package com.kaucjomat.go.domain.usecase

import com.kaucjomat.go.domain.model.MachineStatus
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Wylicza nowe szacowane zapełnienie (%) na podstawie liczby oddanych opakowań i pojemności automatu.
 */
fun estimateNewFillPct(
    currentFillPct: Int,
    addedItems: Int,
    capacity: Int = 500,
): Int {
    if (addedItems <= 0) return currentFillPct.coerceIn(0, 100)
    val safeCapacity = max(1, capacity)
    val deltaPct = ((addedItems.toDouble() / safeCapacity.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(1, 100)
    return min(100, currentFillPct.coerceIn(0, 100) + deltaPct)
}

/**
 * Wyznacza status operacyjny na podstawie nowego poziomu zapełnienia (zachowując awarię).
 */
fun deriveStatusFromFillPct(
    currentStatus: MachineStatus,
    fillPct: Int,
): MachineStatus =
    when {
        currentStatus == MachineStatus.FAULT -> MachineStatus.FAULT
        fillPct >= 100 -> MachineStatus.FULL
        fillPct >= 80 -> MachineStatus.ALMOST_FULL
        else -> MachineStatus.WORKING
    }
