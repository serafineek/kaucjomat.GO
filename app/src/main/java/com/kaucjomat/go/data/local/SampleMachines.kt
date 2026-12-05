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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dane startowe kaucjomatów na terenie województwa podkarpackiego ładowane z zasobu `podkarpacie_machines.json`.
 * Zdjęcia (`photoUrl`) pozostają domyślnie puste, aby aplikacja najpierw pobierała zdjęcie z Google Maps
 * lub własne zdjęcie użytkownika, a ikony sieci stanowiły wyłącznie fallback.
 */
object SampleMachines {
    private val nextId = AtomicLong(2000L)

    private val initialMachines: List<Machine> by lazy { loadInitialMachines() }

    private fun loadInitialMachines(): List<Machine> {
        val stream = SampleMachines::class.java.getResourceAsStream("/podkarpacie_machines.json")
            ?: SampleMachines::class.java.classLoader?.getResourceAsStream("podkarpacie_machines.json")
        val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                Json.parseToJsonElement(raw).jsonArray.mapNotNull { element ->
                    val obj = element.jsonObject
                    val status = when (obj["status"]?.jsonPrimitive?.content) {
                        "ALMOST_FULL" -> MachineStatus.ALMOST_FULL
                        "FULL" -> MachineStatus.FULL
                        "FAULT" -> MachineStatus.FAULT
                        else -> MachineStatus.WORKING
                    }
                    Machine(
                        id = obj["id"]?.jsonPrimitive?.long ?: return@mapNotNull null,
                        code = obj["code"]?.jsonPrimitive?.content ?: return@mapNotNull null,
                        name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null,
                        storeName = obj["storeName"]?.jsonPrimitive?.content ?: return@mapNotNull null,
                        address = obj["address"]?.jsonPrimitive?.content ?: return@mapNotNull null,
                        latitude = obj["latitude"]?.jsonPrimitive?.double ?: return@mapNotNull null,
                        longitude = obj["longitude"]?.jsonPrimitive?.double ?: return@mapNotNull null,
                        status = status,
                        fillPct = obj["fillPct"]?.jsonPrimitive?.int ?: 25,
                        ratingAvg = obj["avgRating"]?.jsonPrimitive?.double ?: 4.6,
                        ratingCount = obj["reviewCount"]?.jsonPrimitive?.int ?: 1,
                        openingHours = obj["openingHours"]?.jsonPrimitive?.content ?: "06:00-22:00",
                    )
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        return fallbackSeedMachines()
    }

    private fun fallbackSeedMachines(): List<Machine> = listOf(
        Machine(4L, "#04", "Kaucjomat #04 • Biedronka", "Biedronka, ul. Rejtana 25", "ul. Rejtana 25, Rzeszów", 50.0308, 22.0165, MachineStatus.WORKING, 32, 4.8, 2, "06:00-22:00"),
        Machine(11L, "#11", "Kaucjomat #11 • Lidl", "Lidl, al. Piłsudskiego 12", "al. Piłsudskiego 12, Rzeszów", 50.0442, 22.0018, MachineStatus.ALMOST_FULL, 86, 4.3, 1, "06:00-22:00"),
        Machine(7L, "#07", "Kaucjomat #07 • Galeria", "Galeria Rzeszów, al. Cieplińskiego", "al. Cieplińskiego 14, Rzeszów", 50.0419, 21.9951, MachineStatus.FAULT, 100, 3.6, 1, "09:00-21:00"),
        Machine(19L, "#19", "Kaucjomat #19 • Kaufland", "Kaufland, ul. Okulickiego 8", "ul. Okulickiego 8, Rzeszów", 50.0521, 21.9789, MachineStatus.WORKING, 18, 4.9, 1, "06:00-23:00"),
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
