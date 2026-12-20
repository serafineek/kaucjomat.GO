package com.kaucjomat.go.domain.usecase

import com.kaucjomat.go.data.local.distanceMetersBetween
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
        machines.filter { matchesQuery(it, trimmed) }
    }

    return when (filter) {
        MapFilter.ALL -> searched
        MapFilter.WORKING -> searched.filter { it.status == MachineStatus.WORKING }
        MapFilter.NOT_FULL -> searched.filter {
            it.fillPct < 80 && it.status != MachineStatus.FAULT && it.status != MachineStatus.FULL
        }
        MapFilter.NEAREST -> searched
            .filter { (it.distanceMeters ?: Int.MAX_VALUE) <= NEAREST_MAX_METERS }
            .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    }
}

/**
 * Zwraca listę podpowiedzi wyszukiwania posortowaną według trafności i dystansu.
 */
fun buildSearchSuggestions(
    machines: List<Machine>,
    query: String,
    limit: Int = 30,
): List<Machine> {
    val trimmed = query.trim().lowercase()
    if (trimmed.length < 2) return emptyList()

    return machines
        .asSequence()
        .filter { matchesQuery(it, trimmed) }
        .sortedWith(
            compareBy<Machine>(
                {
                    !it.storeName.lowercase().startsWith(trimmed) &&
                        !it.address.lowercase().startsWith(trimmed)
                },
                { it.distanceMeters ?: Int.MAX_VALUE },
            ),
        )
        .take(limit)
        .toList()
}

/**
 * Zwraca przewijalną listę najbliższych kaucjomatów posortowaną rosnąco po odległości.
 */
fun buildNearbyMachinesList(
    machines: List<Machine>,
    limit: Int = 30,
): List<Machine> = machines
    .asSequence()
    .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    .take(limit)
    .toList()

/**
 * Wybiera najbliższy sprawny i niepełny kaucjomat (< 80% zapełnienia),
 * z awaryjnym wyborem najbliższego sprawnego punktu gdy wszystkie są prawie pełne.
 */
fun findNearestAvailableMachine(
    machines: List<Machine>,
    maxFillPct: Int = 79,
): Machine? {
    val sortedByDistance = machines.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    return sortedByDistance.firstOrNull {
        it.status == MachineStatus.WORKING && it.fillPct <= maxFillPct
    } ?: sortedByDistance.firstOrNull {
        it.status == MachineStatus.WORKING
    }
}

/**
 * Przelicza dystanse i sortuje kaucjomaty względem wskazanego środka obszaru na mapie.
 */
fun sortMachinesAroundLocation(
    machines: List<Machine>,
    latitude: Double,
    longitude: Double,
): List<Machine> = machines
    .map { machine ->
        machine.copy(
            distanceMeters = distanceMetersBetween(
                lat1 = latitude,
                lon1 = longitude,
                lat2 = machine.latitude,
                lon2 = machine.longitude,
            ),
        )
    }
    .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }

private fun matchesQuery(machine: Machine, normalizedQuery: String): Boolean =
    machine.name.lowercase().contains(normalizedQuery) ||
        machine.storeName.lowercase().contains(normalizedQuery) ||
        machine.address.lowercase().contains(normalizedQuery) ||
        machine.code.lowercase().contains(normalizedQuery)
