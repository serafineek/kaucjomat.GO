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
 * Dane startowe kaucjomatów na terenie województwa podkarpackiego (23 miasta, 50 lokalizacji).
 * Zdjęcia (`photoUrl`) pozostają domyślnie puste, aby aplikacja najpierw pobierała zdjęcie z Google Maps
 * lub własne zdjęcie użytkownika, a ikony sieci stanowiły wyłącznie fallback.
 */
object SampleMachines {
    private val nextId = AtomicLong(100L)

    private val initialMachines = listOf(
        // Rzeszów (14)
        Machine(4L, "#04", "Kaucjomat #04 • Biedronka", "Biedronka, ul. Rejtana 25", "ul. Rejtana 25, Rzeszów", 50.0308, 22.0165, MachineStatus.WORKING, 32, 4.8, 2, "06:00-22:00"),
        Machine(11L, "#11", "Kaucjomat #11 • Lidl", "Lidl, al. Piłsudskiego 12", "al. Piłsudskiego 12, Rzeszów", 50.0442, 22.0018, MachineStatus.ALMOST_FULL, 86, 4.3, 1, "06:00-22:00"),
        Machine(7L, "#07", "Kaucjomat #07 • Galeria", "Galeria Rzeszów, al. Cieplińskiego", "al. Cieplińskiego 14, Rzeszów", 50.0419, 21.9951, MachineStatus.FAULT, 100, 3.6, 1, "09:00-21:00"),
        Machine(19L, "#19", "Kaucjomat #19 • Kaufland", "Kaufland, ul. Okulickiego 8", "ul. Okulickiego 8, Rzeszów", 50.0521, 21.9789, MachineStatus.WORKING, 18, 4.9, 1, "06:00-23:00"),
        Machine(21L, "#21", "Kaucjomat #21 • Kaufland", "Kaufland, al. Rejtana 40", "al. Tadeusza Rejtana 40, Rzeszów", 50.0201, 22.0158, MachineStatus.WORKING, 24, 4.7, 3, "06:00-22:00"),
        Machine(22L, "#22", "Kaucjomat #22 • Kaufland", "Kaufland, al. Okulickiego 14A", "al. Gen. L. Okulickiego 14A, Rzeszów", 50.0498, 21.9892, MachineStatus.WORKING, 41, 4.6, 2, "06:00-22:00"),
        Machine(23L, "#23", "Kaucjomat #23 • Auchan", "Auchan, al. Okulickiego 20", "al. Gen. L. Okulickiego 20, Rzeszów", 50.05495, 21.99115, MachineStatus.WORKING, 29, 4.8, 4, "07:00-22:00"),
        Machine(24L, "#24", "Kaucjomat #24 • Auchan", "Auchan, ul. Paderewskiego 35", "ul. Ignacego Paderewskiego 35, Rzeszów", 50.02763, 22.03506, MachineStatus.ALMOST_FULL, 82, 4.5, 2, "07:00-22:00"),
        Machine(25L, "#25", "Kaucjomat #25 • Lidl", "Lidl, ul. Lubelska 15", "ul. Lubelska 15, Rzeszów", 50.0554, 22.0056, MachineStatus.WORKING, 15, 4.9, 2, "06:00-22:00"),
        Machine(26L, "#26", "Kaucjomat #26 • Lidl", "Lidl, al. Armii Krajowej 98", "al. Armii Krajowej 98, Rzeszów", 50.0323, 22.0324, MachineStatus.WORKING, 47, 4.6, 1, "06:00-22:00"),
        Machine(27L, "#27", "Kaucjomat #27 • Biedronka", "Biedronka, ul. Przemysłowa 3", "ul. Przemysłowa 3, Rzeszów", 50.02438, 21.97294, MachineStatus.WORKING, 36, 4.4, 1, "06:00-22:00"),
        Machine(28L, "#28", "Kaucjomat #28 • Biedronka", "Biedronka, ul. Ofiar Katynia 15", "ul. Ofiar Katynia 15, Rzeszów", 50.05311, 21.97778, MachineStatus.WORKING, 52, 4.5, 2, "06:00-22:00"),
        Machine(29L, "#29", "Kaucjomat #29 • Biedronka", "Biedronka, ul. Strażacka 10", "ul. Strażacka 10, Rzeszów", 50.00156, 22.01772, MachineStatus.WORKING, 21, 4.7, 1, "06:00-22:00"),
        Machine(30L, "#30", "Kaucjomat #30 • Biedronka", "Biedronka, ul. Witolda 8", "ul. Witolda 8, Rzeszów", 50.02980, 22.03710, MachineStatus.ALMOST_FULL, 81, 4.2, 1, "06:00-22:00"),
        // Tarnobrzeg (3)
        Machine(31L, "#31", "Kaucjomat #31 • Lidl Tarnobrzeg", "Lidl, ul. Sikorskiego 6a", "ul. Gen. W. Sikorskiego 6a, Tarnobrzeg", 50.57142, 21.67965, MachineStatus.WORKING, 26, 4.8, 2, "06:00-22:00"),
        Machine(32L, "#32", "Kaucjomat #32 • Biedronka Tarnobrzeg", "Biedronka, ul. Sikorskiego 2b", "ul. Gen. W. Sikorskiego 2b, Tarnobrzeg", 50.56625, 21.67397, MachineStatus.WORKING, 39, 4.6, 1, "06:00-22:00"),
        Machine(33L, "#33", "Kaucjomat #33 • Kaufland Tarnobrzeg", "Kaufland, ul. Sienkiewicza 48", "ul. Henryka Sienkiewicza 48, Tarnobrzeg", 50.57057, 21.68649, MachineStatus.WORKING, 14, 4.9, 3, "06:00-22:00"),
        // Stalowa Wola (4)
        Machine(34L, "#34", "Kaucjomat #34 • Kaufland Stalowa Wola", "Kaufland, ul. KEN 47", "ul. Komisji Edukacji Narodowej 47, Stalowa Wola", 50.56391, 22.05263, MachineStatus.WORKING, 22, 4.8, 2, "06:00-22:00"),
        Machine(35L, "#35", "Kaucjomat #35 • Lidl Stalowa Wola", "Lidl, ul. Poniatowskiego 26B", "ul. gen. J. Poniatowskiego 26B, Stalowa Wola", 50.57072, 22.07185, MachineStatus.WORKING, 35, 4.7, 1, "06:00-22:00"),
        Machine(36L, "#36", "Kaucjomat #36 • Biedronka Stalowa Wola", "Biedronka, al. Jana Pawła II 13", "Al. Jana Pawła II 13, Stalowa Wola", 50.57015, 22.06543, MachineStatus.WORKING, 48, 4.5, 1, "06:00-22:00"),
        Machine(37L, "#37", "Kaucjomat #37 • Biedronka Stalowa Wola", "Biedronka, ul. Okulickiego 2", "ul. Okulickiego 2, Stalowa Wola", 50.56870, 22.05903, MachineStatus.WORKING, 19, 4.6, 1, "06:00-22:00"),
        // Mielec (4)
        Machine(38L, "#38", "Kaucjomat #38 • Lidl Mielec", "Lidl, ul. Moniuszki 14", "ul. Stanisława Moniuszki 14, Mielec", 50.28421, 21.43852, MachineStatus.WORKING, 28, 4.8, 2, "06:00-22:00"),
        Machine(39L, "#39", "Kaucjomat #39 • Biedronka Mielec", "Biedronka, ul. Jagiellończyka 29", "ul. Kazimierza Jagiellończyka 29, Mielec", 50.29950, 21.42976, MachineStatus.WORKING, 44, 4.6, 1, "06:00-22:00"),
        Machine(40L, "#40", "Kaucjomat #40 • Aldi Mielec", "Aldi, ul. Drzewieckiego 42", "ul. Stefana Drzewieckiego 42, Mielec", 50.29720, 21.42769, MachineStatus.WORKING, 16, 4.7, 1, "06:00-22:00"),
        Machine(41L, "#41", "Kaucjomat #41 • Biedronka Mielec", "Biedronka, al. Niepodległości 13", "al. Niepodległości 13, Mielec", 50.29299, 21.43430, MachineStatus.ALMOST_FULL, 83, 4.3, 1, "06:00-22:00"),
        // Dębica (2)
        Machine(42L, "#42", "Kaucjomat #42 • Kaufland Dębica", "Kaufland, ul. Rzeszowska 115", "ul. Rzeszowska 115, Dębica", 50.05318, 21.41909, MachineStatus.WORKING, 31, 4.8, 2, "06:00-22:00"),
        Machine(43L, "#43", "Kaucjomat #43 • Lidl Dębica", "Lidl, ul. Głowackiego 19A", "ul. Głowackiego 19A, Dębica", 50.05244, 21.41165, MachineStatus.WORKING, 25, 4.7, 1, "06:00-22:00"),
        // Krosno (4)
        Machine(44L, "#44", "Kaucjomat #44 • Kaufland Krosno", "Kaufland, ul. Niepodległości 6A", "ul. Niepodległości 6A, Krosno", 49.68758, 21.76767, MachineStatus.WORKING, 33, 4.9, 2, "06:00-22:00"),
        Machine(45L, "#45", "Kaucjomat #45 • Lidl Krosno", "Lidl, ul. Lwowska 49", "ul. Lwowska 49, Krosno", 49.68048, 21.77342, MachineStatus.WORKING, 42, 4.6, 1, "06:00-22:00"),
        Machine(46L, "#46", "Kaucjomat #46 • Lidl Krosno", "Lidl, ul. Lniarska 4", "ul. Lniarska 4, Krosno", 49.68048, 21.77342, MachineStatus.WORKING, 17, 4.7, 1, "06:00-22:00"),
        Machine(47L, "#47", "Kaucjomat #47 • Carrefour Krosno", "Carrefour, ul. Lewakowskiego 5", "ul. Lewakowskiego 5, Krosno", 49.69613, 21.75361, MachineStatus.WORKING, 20, 4.5, 1, "07:00-21:00"),
        // Przemyśl (3)
        Machine(48L, "#48", "Kaucjomat #48 • Kaufland Przemyśl", "Kaufland, ul. Brudzewskiego 1", "ul. Wojciecha Brudzewskiego 1, Przemyśl", 49.79042, 22.78296, MachineStatus.WORKING, 29, 4.8, 2, "06:00-22:00"),
        Machine(49L, "#49", "Kaucjomat #49 • Lidl Przemyśl", "Lidl, ul. 29 Listopada 10", "ul. 29 Listopada 10, Przemyśl", 49.79362, 22.77333, MachineStatus.WORKING, 37, 4.6, 1, "06:00-22:00"),
        Machine(50L, "#50", "Kaucjomat #50 • Lidl Przemyśl", "Lidl, ul. Mickiewicza 46", "ul. Adama Mickiewicza 46, Przemyśl", 49.78191, 22.79204, MachineStatus.WORKING, 15, 4.7, 1, "06:00-22:00"),
        // Jarosław (2)
        Machine(51L, "#51", "Kaucjomat #51 • Kaufland Jarosław", "Kaufland, ul. Przemysłowa 5", "ul. Przemysłowa 5, Jarosław", 50.00946, 22.67642, MachineStatus.WORKING, 23, 4.8, 2, "06:00-22:00"),
        Machine(52L, "#52", "Kaucjomat #52 • Lidl Jarosław", "Lidl, ul. Pruchnicka 8", "ul. Pruchnicka 8, Jarosław", 50.00980, 22.67710, MachineStatus.WORKING, 34, 4.6, 1, "06:00-22:00"),
        // Sanok (2)
        Machine(53L, "#53", "Kaucjomat #53 • Kaufland Sanok", "Kaufland, ul. Królowej Bony 10", "ul. Królowej Bony 10, Sanok", 49.56695, 22.20670, MachineStatus.WORKING, 18, 4.9, 2, "06:00-22:00"),
        Machine(54L, "#54", "Kaucjomat #54 • Lidl Sanok", "Lidl, ul. Kochanowskiego 1", "ul. Ignacego Kochanowskiego 1, Sanok", 49.55662, 22.20556, MachineStatus.WORKING, 41, 4.6, 1, "06:00-22:00"),
        // Jasło (2)
        Machine(55L, "#55", "Kaucjomat #55 • Kaufland Jasło", "Kaufland, ul. Lwowska 24H", "ul. Lwowska 24H, Jasło", 49.74980, 21.49270, MachineStatus.WORKING, 27, 4.7, 1, "06:00-22:00"),
        Machine(56L, "#56", "Kaucjomat #56 • Lidl Jasło", "Lidl, al. Jana Pawła II 37", "ul. Jana Pawła II 37, Jasło", 49.74618, 21.48241, MachineStatus.WORKING, 38, 4.5, 1, "06:00-22:00"),
        // Pozostałe miasta powiatowe i gminne Podkarpacia (14)
        Machine(57L, "#57", "Kaucjomat #57 • Lidl Łańcut", "Lidl, ul. Armii Krajowej 13", "ul. Armii Krajowej 13, Łańcut", 50.06520, 22.23510, MachineStatus.WORKING, 22, 4.8, 1, "06:00-22:00"),
        Machine(58L, "#58", "Kaucjomat #58 • Lidl Leżajsk", "Lidl, ul. Skłodowskiej-Curie 11", "ul. Marii Skłodowskiej-Curie 11, Leżajsk", 50.26280, 22.41850, MachineStatus.WORKING, 19, 4.7, 1, "06:00-22:00"),
        Machine(59L, "#59", "Kaucjomat #59 • Biedronka Przeworsk", "Biedronka, ul. Łańcucka 7", "ul. Łańcucka 7, Przeworsk", 50.06032, 22.48026, MachineStatus.WORKING, 35, 4.5, 1, "06:00-22:00"),
        Machine(60L, "#60", "Kaucjomat #60 • Biedronka Nisko", "Biedronka, ul. Sandomierska 13", "ul. Sandomierska 13, Nisko", 50.52040, 22.13786, MachineStatus.WORKING, 28, 4.6, 1, "06:00-22:00"),
        Machine(61L, "#61", "Kaucjomat #61 • Lidl Nisko", "Lidl, ul. Mireckiej-Loryś 1", "ul. Marii Mireckiej-Loryś 1, Nisko", 50.51820, 22.13950, MachineStatus.WORKING, 14, 4.8, 1, "06:00-22:00"),
        Machine(62L, "#62", "Kaucjomat #62 • Lidl Kolbuszowa", "Lidl, ul. Rzeszowska 11", "ul. Rzeszowska 11, Kolbuszowa", 50.24057, 21.78074, MachineStatus.WORKING, 24, 4.7, 1, "06:00-22:00"),
        Machine(63L, "#63", "Kaucjomat #63 • Lidl Ropczyce", "Lidl, ul. Wyszyńskiego 7", "ul. Wyszyńskiego 7, Ropczyce", 50.05506, 21.61071, MachineStatus.WORKING, 31, 4.6, 1, "06:00-22:00"),
        Machine(64L, "#64", "Kaucjomat #64 • Lidl Lubaczów", "Lidl, ul. Unii Lubelskiej 77", "ul. Unii Lubelskiej 77, Lubaczów", 50.15745, 23.12259, MachineStatus.WORKING, 20, 4.7, 1, "06:00-22:00"),
        Machine(65L, "#65", "Kaucjomat #65 • Lidl Strzyżów", "Lidl, ul. Łukasiewicza 35", "ul. Łukasiewicza 35, Strzyżów", 49.86650, 21.78210, MachineStatus.WORKING, 18, 4.8, 1, "06:00-22:00"),
        Machine(66L, "#66", "Kaucjomat #66 • Lidl Brzozów", "Lidl, ul. Traugutta 26", "ul. Romualda Traugutta 26, Brzozów", 49.69307, 22.02884, MachineStatus.WORKING, 27, 4.6, 1, "06:00-22:00"),
        Machine(67L, "#67", "Kaucjomat #67 • Lidl Lesko", "Lidl, ul. Fredry 2", "ul. Aleksandra Fredry 2, Lesko", 49.47794, 22.32390, MachineStatus.WORKING, 12, 4.9, 1, "06:00-22:00"),
        Machine(68L, "#68", "Kaucjomat #68 • Lidl Ustrzyki Dolne", "Lidl, ul. 29 Listopada 37", "ul. 29 Listopada 37, Ustrzyki Dolne", 49.43175, 22.60060, MachineStatus.WORKING, 16, 4.7, 1, "06:00-22:00"),
        Machine(69L, "#69", "Kaucjomat #69 • Lidl Nowa Dęba", "Lidl, ul. Bieszczadzka 2E", "ul. Bieszczadzka 2E, Nowa Dęba", 50.37567, 21.74662, MachineStatus.WORKING, 30, 4.6, 1, "06:00-22:00"),
        Machine(70L, "#70", "Kaucjomat #70 • Lidl Sędziszów Młp.", "Lidl, ul. Wesoła 10", "ul. Wesoła 10, Sędziszów Małopolski", 50.06320, 21.70510, MachineStatus.WORKING, 25, 4.7, 1, "06:00-22:00"),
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
