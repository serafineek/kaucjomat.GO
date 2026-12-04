package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.usecase.deriveStatusFromFillPct
import com.kaucjomat.go.domain.usecase.estimateNewFillPct
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dane startowe 4 kaucjomatów (Rzeszów) używane przed konfiguracją kluczy Supabase lub w trybie offline.
 */
object SampleMachines {
    private val initialMachines = listOf(
        Machine(
            id = 4L,
            code = "#04",
            name = "Kaucjomat #04 • Biedronka",
            storeName = "Biedronka, ul. Rejtana 25",
            address = "ul. Rejtana 25",
            latitude = 50.0308,
            longitude = 22.0165,
            status = MachineStatus.WORKING,
            fillPct = 32,
            ratingAvg = 4.8,
            ratingCount = 2,
            openingHours = "06:00-22:00",
        ),
        Machine(
            id = 11L,
            code = "#11",
            name = "Kaucjomat #11 • Lidl",
            storeName = "Lidl, al. Piłsudskiego 12",
            address = "al. Piłsudskiego 12",
            latitude = 50.0442,
            longitude = 22.0018,
            status = MachineStatus.ALMOST_FULL,
            fillPct = 86,
            ratingAvg = 4.3,
            ratingCount = 1,
            openingHours = "06:00-22:00",
        ),
        Machine(
            id = 7L,
            code = "#07",
            name = "Kaucjomat #07 • Galeria",
            storeName = "Galeria Rzeszów, al. Cieplińskiego",
            address = "al. Cieplińskiego 14",
            latitude = 50.0419,
            longitude = 21.9951,
            status = MachineStatus.FAULT,
            fillPct = 100,
            ratingAvg = 3.6,
            ratingCount = 1,
            openingHours = "09:00-21:00",
        ),
        Machine(
            id = 19L,
            code = "#19",
            name = "Kaucjomat #19 • Kaufland",
            storeName = "Kaufland, ul. Okulickiego 8",
            address = "ul. Okulickiego 8",
            latitude = 50.0521,
            longitude = 21.9789,
            status = MachineStatus.WORKING,
            fillPct = 18,
            ratingAvg = 4.9,
            ratingCount = 1,
            openingHours = "06:00-23:00",
        ),
    )

    private val state = MutableStateFlow(initialMachines)

    fun withDistancesFrom(userLocation: UserLocation?): List<Machine> =
        computeWithDistances(state.value, userLocation)

    fun observeWithDistancesFrom(userLocation: UserLocation?): Flow<List<Machine>> =
        state.map { list -> computeWithDistances(list, userLocation) }

    fun applyReport(machineId: Long, type: ReportType) {
        state.update { list ->
            list.map { machine ->
                if (machine.id != machineId) {
                    machine
                } else {
                    when (type) {
                        ReportType.FULL -> machine.copy(
                            status = MachineStatus.FULL,
                            fillPct = 100,
                            lastEstimatedLabel = "Zgłoszono przepełnienie przed chwilą",
                        )
                        ReportType.FAULT -> machine.copy(
                            status = MachineStatus.FAULT,
                            lastEstimatedLabel = "Zgłoszono awarię przed chwilą",
                        )
                    }
                }
            }
        }
    }

    fun recordPackageReturn(machineId: Long, itemsCount: Int): Int {
        var nextFillPct = 0
        state.update { list ->
            list.map { machine ->
                if (machine.id != machineId) {
                    machine
                } else {
                    val updatedFill = estimateNewFillPct(
                        currentFillPct = machine.fillPct,
                        addedItems = itemsCount,
                        capacity = machine.capacity,
                    )
                    nextFillPct = updatedFill
                    machine.copy(
                        fillPct = updatedFill,
                        status = deriveStatusFromFillPct(machine.status, updatedFill),
                        lastEstimatedLabel = "Szacowane po ruchu • przed chwilą",
                    )
                }
            }
        }
        return nextFillPct
    }

    private fun computeWithDistances(
        list: List<Machine>,
        userLocation: UserLocation?,
    ): List<Machine> =
        list.map { machine ->
            val distance = userLocation?.let {
                distanceMetersBetween(
                    lat1 = it.latitude,
                    lon1 = it.longitude,
                    lat2 = machine.latitude,
                    lon2 = machine.longitude,
                )
            }
            machine.copy(distanceMeters = distance)
        }.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
}

/**
 * Oblicza odległość w metrach między dwoma punktami GPS wzorem Haversine.
 */
fun distanceMetersBetween(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double,
): Int {
    val earthRadiusMeters = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val sinLat = sin(dLat / 2.0)
    val sinLon = sin(dLon / 2.0)
    val a = sinLat * sinLat +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sinLon * sinLon
    val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    return (earthRadiusMeters * c).roundToInt()
}
