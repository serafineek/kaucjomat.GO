package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import com.kaucjomat.go.domain.usecase.deriveStatusFromFillPct
import com.kaucjomat.go.domain.usecase.estimateNewFillPct
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dane startowe kaucjomatów (Rzeszów oraz Tarnobrzeg) używane przed konfiguracją kluczy Supabase lub w trybie offline.
 */
object SampleMachines {
    private val nextId = AtomicLong(40L)

    private const val PHOTO_BIEDRONKA = "android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_biedronka"
    private const val PHOTO_LIDL = "android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_lidl"
    private const val PHOTO_KAUFLAND = "android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_kaufland"
    private const val PHOTO_AUCHAN = "android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_auchan"
    private const val PHOTO_GALERIA = "android.resource://com.kaucjomat.go/drawable/photo_kaucjomat_galeria"

    private val initialMachines = listOf(
        Machine(
            id = 4L,
            code = "#04",
            name = "Kaucjomat #04 • Biedronka",
            storeName = "Biedronka, ul. Rejtana 25",
            address = "ul. Rejtana 25, Rzeszów",
            latitude = 50.0308,
            longitude = 22.0165,
            status = MachineStatus.WORKING,
            fillPct = 32,
            ratingAvg = 4.8,
            ratingCount = 2,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_BIEDRONKA,
        ),
        Machine(
            id = 11L,
            code = "#11",
            name = "Kaucjomat #11 • Lidl",
            storeName = "Lidl, al. Piłsudskiego 12",
            address = "al. Piłsudskiego 12, Rzeszów",
            latitude = 50.0442,
            longitude = 22.0018,
            status = MachineStatus.ALMOST_FULL,
            fillPct = 86,
            ratingAvg = 4.3,
            ratingCount = 1,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_LIDL,
        ),
        Machine(
            id = 7L,
            code = "#07",
            name = "Kaucjomat #07 • Galeria",
            storeName = "Galeria Rzeszów, al. Cieplińskiego",
            address = "al. Cieplińskiego 14, Rzeszów",
            latitude = 50.0419,
            longitude = 21.9951,
            status = MachineStatus.FAULT,
            fillPct = 100,
            ratingAvg = 3.6,
            ratingCount = 1,
            openingHours = "09:00-21:00",
            photoUrl = PHOTO_GALERIA,
        ),
        Machine(
            id = 19L,
            code = "#19",
            name = "Kaucjomat #19 • Kaufland",
            storeName = "Kaufland, ul. Okulickiego 8",
            address = "ul. Okulickiego 8, Rzeszów",
            latitude = 50.0521,
            longitude = 21.9789,
            status = MachineStatus.WORKING,
            fillPct = 18,
            ratingAvg = 4.9,
            ratingCount = 1,
            openingHours = "06:00-23:00",
            photoUrl = PHOTO_KAUFLAND,
        ),
        Machine(
            id = 21L,
            code = "#21",
            name = "Kaucjomat #21 • Kaufland",
            storeName = "Kaufland, al. Rejtana 40",
            address = "al. Tadeusza Rejtana 40, Rzeszów",
            latitude = 50.0201,
            longitude = 22.0158,
            status = MachineStatus.WORKING,
            fillPct = 24,
            ratingAvg = 4.7,
            ratingCount = 3,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_KAUFLAND,
        ),
        Machine(
            id = 22L,
            code = "#22",
            name = "Kaucjomat #22 • Kaufland",
            storeName = "Kaufland, al. Okulickiego 14A",
            address = "al. Gen. L. Okulickiego 14A, Rzeszów",
            latitude = 50.0498,
            longitude = 21.9892,
            status = MachineStatus.WORKING,
            fillPct = 41,
            ratingAvg = 4.6,
            ratingCount = 2,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_KAUFLAND,
        ),
        Machine(
            id = 23L,
            code = "#23",
            name = "Kaucjomat #23 • Auchan",
            storeName = "Auchan, al. Okulickiego 20",
            address = "al. Gen. L. Okulickiego 20, Rzeszów",
            latitude = 50.05495,
            longitude = 21.99115,
            status = MachineStatus.WORKING,
            fillPct = 29,
            ratingAvg = 4.8,
            ratingCount = 4,
            openingHours = "07:00-22:00",
            photoUrl = PHOTO_AUCHAN,
        ),
        Machine(
            id = 24L,
            code = "#24",
            name = "Kaucjomat #24 • Auchan",
            storeName = "Auchan, ul. Paderewskiego 35",
            address = "ul. Ignacego Paderewskiego 35, Rzeszów",
            latitude = 50.02763,
            longitude = 22.03506,
            status = MachineStatus.ALMOST_FULL,
            fillPct = 82,
            ratingAvg = 4.5,
            ratingCount = 2,
            openingHours = "07:00-22:00",
            photoUrl = PHOTO_AUCHAN,
        ),
        Machine(
            id = 25L,
            code = "#25",
            name = "Kaucjomat #25 • Lidl",
            storeName = "Lidl, ul. Lubelska 15",
            address = "ul. Lubelska 15, Rzeszów",
            latitude = 50.0554,
            longitude = 22.0056,
            status = MachineStatus.WORKING,
            fillPct = 15,
            ratingAvg = 4.9,
            ratingCount = 2,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_LIDL,
        ),
        Machine(
            id = 26L,
            code = "#26",
            name = "Kaucjomat #26 • Lidl",
            storeName = "Lidl, al. Armii Krajowej 98",
            address = "al. Armii Krajowej 98, Rzeszów",
            latitude = 50.0323,
            longitude = 22.0324,
            status = MachineStatus.WORKING,
            fillPct = 47,
            ratingAvg = 4.6,
            ratingCount = 1,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_LIDL,
        ),
        Machine(
            id = 27L,
            code = "#27",
            name = "Kaucjomat #27 • Biedronka",
            storeName = "Biedronka, ul. Przemysłowa 3",
            address = "ul. Przemysłowa 3, Rzeszów",
            latitude = 50.02438,
            longitude = 21.97294,
            status = MachineStatus.WORKING,
            fillPct = 36,
            ratingAvg = 4.4,
            ratingCount = 1,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_BIEDRONKA,
        ),
        Machine(
            id = 28L,
            code = "#28",
            name = "Kaucjomat #28 • Biedronka",
            storeName = "Biedronka, ul. Ofiar Katynia 15",
            address = "ul. Ofiar Katynia 15, Rzeszów",
            latitude = 50.05311,
            longitude = 21.97778,
            status = MachineStatus.WORKING,
            fillPct = 52,
            ratingAvg = 4.5,
            ratingCount = 2,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_BIEDRONKA,
        ),
        Machine(
            id = 29L,
            code = "#29",
            name = "Kaucjomat #29 • Biedronka",
            storeName = "Biedronka, ul. Strażacka 10",
            address = "ul. Strażacka 10, Rzeszów",
            latitude = 50.00156,
            longitude = 22.01772,
            status = MachineStatus.WORKING,
            fillPct = 21,
            ratingAvg = 4.7,
            ratingCount = 1,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_BIEDRONKA,
        ),
        Machine(
            id = 30L,
            code = "#30",
            name = "Kaucjomat #30 • Biedronka",
            storeName = "Biedronka, ul. Witolda 8",
            address = "ul. Witolda 8, Rzeszów",
            latitude = 50.02980,
            longitude = 22.03710,
            status = MachineStatus.ALMOST_FULL,
            fillPct = 81,
            ratingAvg = 4.2,
            ratingCount = 1,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_BIEDRONKA,
        ),
        // Tarnobrzeg
        Machine(
            id = 31L,
            code = "#31",
            name = "Kaucjomat #31 • Lidl Tarnobrzeg",
            storeName = "Lidl, ul. Sikorskiego 6a",
            address = "ul. Gen. W. Sikorskiego 6a, Tarnobrzeg",
            latitude = 50.57142,
            longitude = 21.67965,
            status = MachineStatus.WORKING,
            fillPct = 26,
            ratingAvg = 4.8,
            ratingCount = 2,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_LIDL,
        ),
        Machine(
            id = 32L,
            code = "#32",
            name = "Kaucjomat #32 • Biedronka Tarnobrzeg",
            storeName = "Biedronka, ul. Sikorskiego 2b",
            address = "ul. Gen. W. Sikorskiego 2b, Tarnobrzeg",
            latitude = 50.56625,
            longitude = 21.67397,
            status = MachineStatus.WORKING,
            fillPct = 39,
            ratingAvg = 4.6,
            ratingCount = 1,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_BIEDRONKA,
        ),
        Machine(
            id = 33L,
            code = "#33",
            name = "Kaucjomat #33 • Kaufland Tarnobrzeg",
            storeName = "Kaufland, ul. Sienkiewicza 48",
            address = "ul. Henryka Sienkiewicza 48, Tarnobrzeg",
            latitude = 50.57057,
            longitude = 21.68649,
            status = MachineStatus.WORKING,
            fillPct = 14,
            ratingAvg = 4.9,
            ratingCount = 3,
            openingHours = "06:00-22:00",
            photoUrl = PHOTO_KAUFLAND,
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
        when (type) {
            ReportType.FULL -> SampleStoreAlerts.addAlert(
                machineId = machineId,
                title = "Kaucjomat pełny – wymagana obsługa",
                message = "Użytkownik zgłosił przepełnienie automatu (100%).",
            )
            ReportType.FAULT -> SampleStoreAlerts.addAlert(
                machineId = machineId,
                title = "Zgłoszono awarię automatu",
                message = "Użytkownik zgłosił usterkę techniczną.",
            )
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
        SampleStoreStats.recordReturn(machineId, itemsCount)
        return nextFillPct
    }

    /**
     * Dodaje nowy lub aktualizuje istniejący kaucjomat w trybie demo / offline.
     */
    fun upsertMachine(input: MachineUpsertInput): Machine? {
        val cleanCode = input.code.trim()
        val cleanName = input.name.trim()
        val cleanStore = input.storeName.trim()
        val cleanAddress = input.address.trim()
        val cleanHours = input.openingHours.trim().ifBlank { "06:00-22:00" }
        val boundedFill = input.fillPct.coerceIn(0, 100)
        val boundedCapacity = input.capacity.coerceAtLeast(1)

        if (input.id == null) {
            val created = Machine(
                id = nextId.incrementAndGet(),
                code = cleanCode,
                name = cleanName,
                storeName = cleanStore,
                address = cleanAddress,
                latitude = input.latitude,
                longitude = input.longitude,
                status = input.status,
                fillPct = boundedFill,
                ratingAvg = 5.0,
                ratingCount = 0,
                openingHours = cleanHours,
                photoUrl = input.photoUrl,
                capacity = boundedCapacity,
                lastEstimatedLabel = "Dodano przez administratora",
            )
            state.update { listOf(created) + it }
            return created
        }

        var updatedMachine: Machine? = null
        state.update { list ->
            list.map { existing ->
                if (existing.id != input.id) {
                    existing
                } else {
                    existing.copy(
                        code = cleanCode,
                        name = cleanName,
                        storeName = cleanStore,
                        address = cleanAddress,
                        latitude = input.latitude,
                        longitude = input.longitude,
                        status = input.status,
                        fillPct = boundedFill,
                        openingHours = cleanHours,
                        photoUrl = input.photoUrl,
                        capacity = boundedCapacity,
                        lastEstimatedLabel = "Zaktualizowano przez admina",
                    ).also { updatedMachine = it }
                }
            }
        }
        return updatedMachine
    }

    /**
     * Usuwa kaucjomat o podanym identyfikatorze w trybie demo / offline.
     */
    fun deleteMachine(machineId: Long): Boolean {
        var removed = false
        state.update { list ->
            val filtered = list.filterNot { it.id == machineId }
            removed = filtered.size != list.size
            filtered
        }
        return removed
    }

    /**
     * Resetuje zapełnienie kaucjomatu do 0% i status na sprawny po opróżnieniu przez sklep.
     */
    fun markMachineEmptied(machineId: Long): Machine? {
        var updatedMachine: Machine? = null
        state.update { list ->
            list.map { machine ->
                if (machine.id != machineId) {
                    machine
                } else {
                    machine.copy(
                        fillPct = 0,
                        status = MachineStatus.WORKING,
                        lastEstimatedLabel = "Opróżniony przez obsługę • przed chwilą",
                    ).also { updatedMachine = it }
                }
            }
        }
        if (updatedMachine != null) {
            SampleStoreAlerts.resolveAllForMachine(machineId)
            SampleStoreAlerts.addAlert(
                machineId = machineId,
                title = "Kosz opróżniony przez obsługę (0%)",
                message = "Obsługa sklepu oznaczyła automat jako opróżniony.",
                isResolved = true,
            )
        }
        return updatedMachine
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
