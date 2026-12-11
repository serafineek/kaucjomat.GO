package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import com.kaucjomat.go.domain.usecase.deriveStatusFromFillPct
import com.kaucjomat.go.domain.usecase.estimateNewFillPct
import com.kaucjomat.go.location.UserLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Serializable
private data class SeedMachineEntry(
    val id: Long,
    val code: String,
    val name: String,
    val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val status: String = "WORKING",
    val fillPct: Int = 25,
    val avgRating: Double = 4.6,
    val reviewCount: Int = 1,
    val openingHours: String = "06:00-22:00",
)

/**
 * Dane startowe kaucjomatów na terenie całej Polski ładowane z zasobu `poland_machines.json`.
 * Zdjęcia (`photoUrl`) pozostają domyślnie puste, aby aplikacja pobierała zdjęcie dopiero wtedy,
 * gdy użytkownik wyszuka lub otworzy punkt i zdjęcia jeszcze nie ma w bazie.
 */
object SampleMachines {
    private val nextId = AtomicLong(100_000L)
    private val seedJson = Json { ignoreUnknownKeys = true }

    private val initialMachines: List<Machine> by lazy { loadInitialMachines() }

    private fun loadInitialMachines(): List<Machine> {
        val stream = SampleMachines::class.java.getResourceAsStream("/poland_machines.json")
            ?: SampleMachines::class.java.classLoader?.getResourceAsStream("poland_machines.json")
            ?: SampleMachines::class.java.getResourceAsStream("/podkarpacie_machines.json")
            ?: SampleMachines::class.java.classLoader?.getResourceAsStream("podkarpacie_machines.json")
        val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                seedJson.decodeFromString<List<SeedMachineEntry>>(raw).map { item ->
                    val status = when (item.status) {
                        "ALMOST_FULL" -> MachineStatus.ALMOST_FULL
                        "FULL" -> MachineStatus.FULL
                        "FAULT" -> MachineStatus.FAULT
                        else -> MachineStatus.WORKING
                    }
                    Machine(
                        id = item.id,
                        code = item.code,
                        name = item.name,
                        storeName = item.storeName,
                        address = item.address,
                        latitude = item.latitude,
                        longitude = item.longitude,
                        status = status,
                        fillPct = item.fillPct,
                        ratingAvg = item.avgRating,
                        ratingCount = item.reviewCount,
                        openingHours = item.openingHours,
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

    private val state: MutableStateFlow<List<Machine>> by lazy {
        MutableStateFlow(initialMachines)
    }

    /**
     * Wstępnie ładuje 5 MB bazę `poland_machines.json` w tle (Dispatchers.IO),
     * np. w trakcie animacji ekranu startowego, żeby przejście na mapę było natychmiastowe (0 ms na Main).
     */
    suspend fun prewarm() {
        withContext(Dispatchers.IO) {
            state.value
        }
    }

    fun withDistancesFrom(userLocation: UserLocation?): List<Machine> =
        computeWithDistances(state.value, userLocation)

    fun observeWithDistancesFrom(userLocation: UserLocation?): Flow<List<Machine>> =
        state.map { list -> computeWithDistances(list, userLocation) }
            .flowOn(Dispatchers.Default)

    /**
     * Błyskawicznie filtruje najbliższe punkty w promieniu [radiusMeters] (z szybkim bounding-box przed Haversine)
     * w wątku roboczym `Dispatchers.Default`, dzięki czemu mapa nie renderuje 18 602 pinów naraz.
     */
    fun observeNearbyFrom(
        userLocation: UserLocation?,
        radiusMeters: Int = 85_000,
        maxResults: Int = 800,
    ): Flow<List<Machine>> =
        state.map { list ->
            computeNearbyWithDistances(list, userLocation, radiusMeters, maxResults)
        }.flowOn(Dispatchers.Default)

    suspend fun searchLocal(
        query: String,
        userLocation: UserLocation?,
        maxResults: Int = 80,
    ): List<Machine> = withContext(Dispatchers.Default) {
        val trimmed = query.trim().lowercase()
        if (trimmed.length < 2) return@withContext emptyList()
        val matched = state.value.asSequence()
            .filter { m ->
                m.address.lowercase().contains(trimmed) ||
                    m.storeName.lowercase().contains(trimmed) ||
                    m.name.lowercase().contains(trimmed) ||
                    m.code.lowercase().contains(trimmed)
            }
            .map { m ->
                val dist = userLocation?.let {
                    distanceMetersBetween(it.latitude, it.longitude, m.latitude, m.longitude)
                }
                m.copy(distanceMeters = dist)
            }
            .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
            .take(maxResults)
            .toList()
        matched
    }

    suspend fun findById(
        machineId: Long,
        userLocation: UserLocation?,
    ): Machine? = withContext(Dispatchers.Default) {
        val found = state.value.firstOrNull { it.id == machineId } ?: return@withContext null
        val dist = userLocation?.let {
            distanceMetersBetween(it.latitude, it.longitude, found.latitude, found.longitude)
        }
        found.copy(distanceMeters = dist)
    }

    suspend fun findByIds(
        machineIds: Set<Long>,
        userLocation: UserLocation?,
    ): List<Machine> = withContext(Dispatchers.Default) {
        if (machineIds.isEmpty()) return@withContext emptyList()
        state.value
            .filter { machineIds.contains(it.id) }
            .map { m ->
                val dist = userLocation?.let {
                    distanceMetersBetween(it.latitude, it.longitude, m.latitude, m.longitude)
                }
                m.copy(distanceMeters = dist)
            }
            .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    }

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
                title = "Kaucjomat pełny - wymagana obsługa",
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

    private fun computeNearbyWithDistances(
        list: List<Machine>,
        userLocation: UserLocation?,
        radiusMeters: Int,
        maxResults: Int,
    ): List<Machine> {
        if (userLocation == null) {
            return list.take(maxResults)
        }
        // Szybki pre-filtr prostokątny (1° szerokości ≈ 111 km, 1° długości w Polsce ≈ 69 km)
        val latDelta = (radiusMeters / 111_000.0) * 1.15
        val lngDelta = (radiusMeters / 68_000.0) * 1.15
        val nearby = ArrayList<Machine>(maxResults.coerceAtMost(1024))
        for (machine in list) {
            if (abs(machine.latitude - userLocation.latitude) > latDelta) continue
            if (abs(machine.longitude - userLocation.longitude) > lngDelta) continue
            val dist = distanceMetersBetween(
                lat1 = userLocation.latitude,
                lon1 = userLocation.longitude,
                lat2 = machine.latitude,
                lon2 = machine.longitude,
            )
            if (dist <= radiusMeters) {
                nearby.add(machine.copy(distanceMeters = dist))
            }
        }
        nearby.sortBy { it.distanceMeters ?: Int.MAX_VALUE }
        return if (nearby.size > maxResults) nearby.subList(0, maxResults) else nearby
    }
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
    val a = (sinLat * sinLat +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sinLon * sinLon)
        .coerceIn(0.0, 1.0)
    val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    return (earthRadiusMeters * c).roundToInt()
}
