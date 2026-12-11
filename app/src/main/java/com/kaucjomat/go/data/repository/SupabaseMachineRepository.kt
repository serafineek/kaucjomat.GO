package com.kaucjomat.go.data.repository

import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.MachineDto
import com.kaucjomat.go.data.remote.dto.UpsertMachineRequest
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.repository.MachineRepository
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import com.kaucjomat.go.location.POLAND_CENTER_LOCATION
import com.kaucjomat.go.location.UserLocation
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

private const val NEARBY_RADIUS_METERS = 85_000
private const val NEARBY_MAX_RESULTS = 900
private const val REMOTE_SEARCH_LIMIT = 80
private const val CACHE_TTL_MS = 120_000L
private const val REALTIME_DEBOUNCE_MS = 1_500L

/**
 * Repozytorium kaucjomatów zoptymalizowane pod darmowy plan Supabase (Free Tier):
 * - pobiera punkty najbliższe widocznemu obszarowi (`get_machines_nearby_fast`) bez pełnego skanu 18,6k wierszy,
 * - obsługuje odczyt pojedynczej maszyny i zbioru ulubionych z całej Polski (`getMachineById`, `getMachinesByIds`),
 * - bezpiecznie sprząta kanały Realtime (`NonCancellable` + `removeChannel`) i przepuszcza `CancellationException`.
 */
class SupabaseMachineRepository : MachineRepository {

    private val cacheMutex = Mutex()
    private val cacheGeneration = AtomicLong(0L)
    private val refreshTrigger = MutableStateFlow(0L)
    private val machinesById = ConcurrentHashMap<Long, Machine>()

    @Volatile
    private var cachedMachines: List<Machine> = emptyList()

    @Volatile
    private var cachedAreaKey: String? = null

    @Volatile
    private var lastFetchedAtMs: Long = 0L

    override fun observeMachines(userLocation: UserLocation?): Flow<List<Machine>> = flow {
        val client = SupabaseClientProvider.client
        if (client == null) {
            emitAll(
                SampleMachines.observeNearbyFrom(
                    userLocation = userLocation,
                    radiusMeters = NEARBY_RADIUS_METERS,
                    maxResults = NEARBY_MAX_RESULTS,
                ),
            )
            return@flow
        }

        val initial = fetchMachines(userLocation).getOrElse { emptyList() }
        emit(initial)

        val channel = client.realtime.channel("machines-live-${System.currentTimeMillis()}")
        var lastReloadAtMs = 0L
        try {
            val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "machines"
            }
            channel.subscribe()
            changes.collect {
                val now = System.currentTimeMillis()
                val elapsed = now - lastReloadAtMs
                if (elapsed < REALTIME_DEBOUNCE_MS) {
                    delay(REALTIME_DEBOUNCE_MS - elapsed)
                }
                lastReloadAtMs = System.currentTimeMillis()
                invalidateCache()
                fetchMachines(userLocation).onSuccess { refreshed ->
                    emit(refreshed)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Gdy Realtime jest niedostępny, odświeżaj po jawnej inwalidacji z mutacji aplikacji
            refreshTrigger.collect { tick ->
                if (tick > 0L) {
                    fetchMachines(userLocation).onSuccess { refreshed ->
                        emit(refreshed)
                    }
                }
            }
        } finally {
            withContext(NonCancellable) {
                runCatching { channel.unsubscribe() }
                runCatching { client.realtime.removeChannel(channel) }
            }
        }
    }

    override suspend fun fetchMachines(userLocation: UserLocation?): Result<List<Machine>> {
        val client = SupabaseClientProvider.client
            ?: return Result.success(SampleMachines.withDistancesFrom(userLocation))

        val effectiveLocation = userLocation ?: POLAND_CENTER_LOCATION
        val areaKey = areaCacheKey(effectiveLocation)
        val cached = cachedMachines
        val now = System.currentTimeMillis()
        if (cached.isNotEmpty() && cachedAreaKey == areaKey && (now - lastFetchedAtMs) < CACHE_TTL_MS) {
            return Result.success(sortWithDistances(cached, userLocation))
        }

        return try {
            cacheMutex.withLock {
                val freshNow = System.currentTimeMillis()
                val existing = cachedMachines
                val baseList = if (existing.isNotEmpty() && cachedAreaKey == areaKey && (freshNow - lastFetchedAtMs) < CACHE_TTL_MS) {
                    existing
                } else {
                    val startGeneration = cacheGeneration.get()
                    val loaded = fetchFromSupabase(client, effectiveLocation)
                    if (loaded != null) {
                        loaded.forEach { machinesById[it.id] = it }
                        if (cacheGeneration.get() == startGeneration) {
                            cachedMachines = loaded
                            cachedAreaKey = areaKey
                            lastFetchedAtMs = System.currentTimeMillis()
                        }
                        loaded
                    } else {
                        existing
                    }
                }
                Result.success(sortWithDistances(baseList, userLocation))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Result.failure(err)
        }
    }

    override suspend fun getMachineById(
        machineId: Long,
        userLocation: UserLocation?,
    ): Machine? {
        val client = SupabaseClientProvider.client
        if (client == null) {
            return SampleMachines.findById(machineId, userLocation)
        }

        val remote = try {
            client.postgrest.from("machines")
                .select {
                    filter { eq("id", machineId) }
                    limit(1)
                }
                .decodeList<MachineDto>()
                .firstOrNull()
                ?.toDomain()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }

        val resolved = remote ?: machinesById[machineId] ?: return null
        machinesById[resolved.id] = resolved
        return withDistance(resolved, userLocation)
    }

    override suspend fun getMachinesByIds(
        machineIds: Set<Long>,
        userLocation: UserLocation?,
    ): List<Machine> {
        if (machineIds.isEmpty()) return emptyList()
        val client = SupabaseClientProvider.client
        if (client == null) {
            return SampleMachines.findByIds(machineIds, userLocation)
        }

        val remote = try {
            client.postgrest.from("machines")
                .select {
                    filter { isIn("id", machineIds.toList()) }
                }
                .decodeList<MachineDto>()
                .map { it.toDomain() }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            machineIds.mapNotNull { machinesById[it] }
        }

        remote.forEach { machinesById[it.id] = it }
        return sortWithDistances(remote, userLocation)
    }

    override suspend fun fetchStoreOwnedMachines(
        ownerUserId: String?,
        isAdmin: Boolean,
    ): List<Machine> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            return SampleMachines.withDistancesFrom(null).take(50)
        }
        if (!isAdmin && ownerUserId.isNullOrBlank()) return emptyList()

        return try {
            val dtos = client.postgrest.from("machines")
                .select {
                    if (!isAdmin && !ownerUserId.isNullOrBlank()) {
                        filter { eq("store_owner_id", ownerUserId) }
                    }
                    order(column = "id", order = Order.ASCENDING)
                    limit(200)
                }
                .decodeList<MachineDto>()
            val list = dtos.map { it.toDomain() }
            list.forEach { machinesById[it.id] = it }
            list
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun searchRemoteMachines(
        query: String,
        userLocation: UserLocation?,
    ): List<Machine> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        val client = SupabaseClientProvider.client
        if (client == null) {
            return SampleMachines.searchLocal(
                query = trimmed,
                userLocation = userLocation ?: POLAND_CENTER_LOCATION,
                maxResults = REMOTE_SEARCH_LIMIT,
            )
        }

        val ref = userLocation ?: POLAND_CENTER_LOCATION
        return try {
            val params = buildJsonObject {
                put("p_query", trimmed)
                put("user_lat", ref.latitude)
                put("user_lng", ref.longitude)
                put("max_results", REMOTE_SEARCH_LIMIT)
            }
            val found = client.postgrest
                .rpc("search_machines_pl", params)
                .decodeList<MachineDto>()
                .map { dto -> withDistance(dto.toDomain(), userLocation) }
            found.forEach { machinesById[it.id] = it }
            found
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchFromSupabase(
        client: io.github.jan.supabase.SupabaseClient,
        referenceLocation: UserLocation,
    ): List<Machine>? {
        val fastResult = try {
            val params = buildJsonObject {
                put("user_lat", referenceLocation.latitude)
                put("user_lng", referenceLocation.longitude)
                put("max_distance_meters", NEARBY_RADIUS_METERS)
                put("max_results", NEARBY_MAX_RESULTS)
            }
            client.postgrest.rpc("get_machines_nearby_fast", params).decodeList<MachineDto>()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }

        // Rozróżniamy poprawny pusty wynik (emptyList) od błędu RPC (null) - brak skanowania 18,6k wierszy!
        if (fastResult != null) {
            return fastResult.map { it.toDomain() }
        }

        val legacyResult = try {
            val params = buildJsonObject {
                put("user_lat", referenceLocation.latitude)
                put("user_lng", referenceLocation.longitude)
                put("max_distance_meters", NEARBY_RADIUS_METERS)
            }
            client.postgrest.rpc("get_nearest_machines", params).decodeList<MachineDto>()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }

        return legacyResult?.map { it.toDomain() }
    }

    private fun areaCacheKey(userLocation: UserLocation): String {
        val latBucket = (userLocation.latitude * 10.0).roundToInt()
        val lngBucket = (userLocation.longitude * 10.0).roundToInt()
        return "$latBucket|$lngBucket"
    }

    override fun invalidateCache() {
        cacheGeneration.incrementAndGet()
        lastFetchedAtMs = 0L
        cachedAreaKey = null
        refreshTrigger.update { it + 1L }
    }

    private fun withDistance(machine: Machine, userLocation: UserLocation?): Machine {
        if (userLocation == null) return machine
        val distance = distanceMetersBetween(
            lat1 = userLocation.latitude,
            lon1 = userLocation.longitude,
            lat2 = machine.latitude,
            lon2 = machine.longitude,
        )
        return machine.copy(distanceMeters = distance)
    }

    private fun sortWithDistances(
        machines: List<Machine>,
        userLocation: UserLocation?,
    ): List<Machine> {
        if (userLocation == null) return machines
        return machines.map { withDistance(it, userLocation) }
            .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
    }

    override suspend fun upsertMachine(input: MachineUpsertInput): Result<Machine> {
        val cleanCode = input.code.trim()
        val cleanName = input.name.trim()
        val cleanStore = input.storeName.trim()
        val cleanAddress = input.address.trim()
        if (cleanCode.isBlank() || cleanName.isBlank() || cleanStore.isBlank() || cleanAddress.isBlank()) {
            return Result.failure(IllegalArgumentException("Uzupełnij kod, nazwę, sklep oraz adres kaucjomatu."))
        }
        if (!input.latitude.isFinite() || !input.longitude.isFinite() ||
            input.latitude !in -90.0..90.0 || input.longitude !in -180.0..180.0
        ) {
            return Result.failure(IllegalArgumentException("Podaj poprawne współrzędne GPS kaucjomatu."))
        }
        if (input.capacity <= 0) {
            return Result.failure(IllegalArgumentException("Pojemność automatu musi być dodatnia."))
        }
        val cleanPhotoUrl = input.photoUrl?.trim()?.takeIf { it.isNotBlank() }
        if (cleanPhotoUrl != null && !cleanPhotoUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("Adres URL zdjęcia musi zaczynać się od https://."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            val saved = SampleMachines.upsertMachine(input.copy(photoUrl = cleanPhotoUrl))
                ?: return Result.failure(IllegalArgumentException("Nie znaleziono kaucjomatu o id ${input.id}."))
            return Result.success(saved)
        }

        val payload = UpsertMachineRequest(
            code = cleanCode,
            name = cleanName,
            storeName = cleanStore,
            address = cleanAddress,
            latitude = input.latitude,
            longitude = input.longitude,
            status = input.status.dbValue,
            fillPct = input.fillPct.coerceIn(0, 100),
            openingHours = input.openingHours.trim().ifBlank { "06:00-22:00" },
            capacity = input.capacity,
            photoUrl = cleanPhotoUrl,
        )

        return runCatching {
            val dto = if (input.id == null) {
                client.postgrest.from("machines")
                    .insert(payload) { select() }
                    .decodeSingle<MachineDto>()
            } else {
                client.postgrest.from("machines")
                    .update(payload) {
                        filter { eq("id", input.id) }
                        select()
                    }
                    .decodeSingle<MachineDto>()
            }
            val saved = dto.toDomain()
            if (saved.photoUrl.isNullOrBlank()) {
                LearnedPhotoCache.clearForMachine(saved.id)
            } else {
                LearnedPhotoCache.saveRemotePhotoUrl(saved.id, saved.photoUrl)
            }
            machinesById[saved.id] = saved
            invalidateCache()
            saved
        }
    }

    override suspend fun deleteMachine(machineId: Long): Result<Unit> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val removed = SampleMachines.deleteMachine(machineId)
            return if (removed) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Nie znaleziono kaucjomatu o id $machineId."))
            }
        }

        return runCatching {
            val deleted = client.postgrest.from("machines")
                .delete {
                    filter { eq("id", machineId) }
                    select()
                }
                .decodeList<MachineDto>()
            if (deleted.isEmpty()) {
                error("Nie udało się usunąć kaucjomatu o id $machineId (brak uprawnień lub nie istnieje).")
            }
            machinesById.remove(machineId)
            invalidateCache()
        }
    }

    override suspend fun markMachineEmptied(machineId: Long): Result<Machine> {
        val client = SupabaseClientProvider.client
        if (client == null) {
            val updated = SampleMachines.markMachineEmptied(machineId)
                ?: return Result.failure(IllegalArgumentException("Nie znaleziono kaucjomatu o id $machineId."))
            return Result.success(updated)
        }

        return runCatching {
            val params = buildJsonObject {
                put("p_machine_id", machineId)
            }
            val updated = client.postgrest
                .rpc("mark_machine_emptied", params)
                .decodeAs<MachineDto>()
                .toDomain()
            machinesById[updated.id] = updated
            invalidateCache()
            updated
        }
    }
}
