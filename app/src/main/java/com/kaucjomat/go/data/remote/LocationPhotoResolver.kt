package com.kaucjomat.go.data.remote

import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.domain.model.Machine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import java.util.concurrent.ConcurrentHashMap

/**
 * Rozwiązuje adres zdjęcia dla kaucjomatu dopiero w momencie otwarcia/wyszukania punktu:
 * 1. Zapisane zdjęcie z bazy Supabase (`machine.photoUrl`),
 * 2. Zapisane lokalnie „nauczone” zdjęcie na urządzeniu,
 * 3. Jednorazowe pobranie z Google Places API (z deduplikacją i ochroną limitu), zapis lokalny oraz sync do Supabase.
 */
object LocationPhotoResolver {

    private val inFlight = ConcurrentHashMap<Long, Deferred<String?>>()

    suspend fun resolveForMachine(machine: Machine): String? {
        machine.photoUrl?.takeIf { it.isNotBlank() }?.let { return it }

        LearnedPhotoCache.getLearnedPhotoUri(machine.id)?.let { return it }

        if (LearnedPhotoCache.isKnownMissing(machine.id)) return null

        val created = CompletableDeferred<String?>()
        val existing = inFlight.putIfAbsent(machine.id, created)
        if (existing != null) {
            return existing.await()
        }

        return try {
            val resolved = resolveAndLearnUncached(machine)
            created.complete(resolved)
            resolved
        } catch (t: Throwable) {
            created.complete(null)
            throw t
        } finally {
            inFlight.remove(machine.id, created)
        }
    }

    private suspend fun resolveAndLearnUncached(machine: Machine): String? {
        val googleMediaUrl = GooglePlacePhotoResolver.resolvePhotoUrl(
            storeName = machine.storeName,
            address = machine.address,
            latitude = machine.latitude,
            longitude = machine.longitude,
        )
        if (googleMediaUrl == null) {
            LearnedPhotoCache.markKnownMissing(machine.id)
            return null
        }

        val bytes = GooglePlacePhotoResolver.downloadPhotoBytes(googleMediaUrl)
            ?: return null

        val savedLocalUri = LearnedPhotoCache.saveLearnedPhoto(machine.id, bytes)
        LearnedPhotoCache.syncLearnedPhotoToSupabase(machine.id, bytes)

        return savedLocalUri
    }

    suspend fun resolvePhotoUrl(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
    ): String? = GooglePlacePhotoResolver.resolvePhotoUrl(
        storeName = storeName,
        address = address,
        latitude = latitude,
        longitude = longitude,
    )
}
