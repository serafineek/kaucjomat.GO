package com.kaucjomat.go.domain.usecase

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.MapFilter

private const val NEAREST_MAX_METERS = 1_200

/**
 * Filtruje kaucjomaty według zapytania tekstowego (adres, nazwa sklepu, kod) oraz wybranego filtra mapy.
 */
fun filterMachines(
    machines: List<Machine>,
    query: String,
    filter: MapFilter,
): List<Machine> {
    val trimmed = query.trim().lowercase()

    val searched = if (trimmed.isEmpty()) {
        machines
    } else {
        machines.filter { m ->
            m.name.lowercase().contains(trimmed) ||
                m.storeName.lowercase().contains(trimmed) ||
                m.address.lowercase().contains(trimmed) ||
                m.code.lowercase().contains(trimmed)
        }
    }

    return when (filter) {
        MapFilter.ALL -> searched
        MapFilter.WORKING -> searched.filter { it.status == MachineStatus.WORKING }
        MapFilter.NOT_FULL -> searched.filter { it.fillPct < 80 && it.status != MachineStatus.FAULT }
        MapFilter.NEAREST -> searched
            .filter { (it.distanceMeters ?: Int.MAX_VALUE) <= NEAREST_MAX_METERS }
            .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    }
}
