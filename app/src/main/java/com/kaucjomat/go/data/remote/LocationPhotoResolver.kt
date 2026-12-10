package com.kaucjomat.go.data.remote

import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.domain.model.Machine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Rozwiązuje adres zdjęcia dla kaucjomatu dopiero w momencie otwarcia/wyszukania punktu:
 * 1. Zapisane zdjęcie z bazy Supabase (`machine.photoUrl`),
 * 2. Zapisane lokalnie „nauczone” zdjęcie na urządzeniu,
 * 3. Bezpieczne pobranie przez Edge Function `resolve-place-photo` (lub bezpieczny fallback bez `?key=`),
 *    z deduplikacją współbieżnych zapytań i izolacją anulowania wywołującego.
 */
object LocationPhotoResolver {

    private val resolverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<Long, Deferred<String?>>()

    suspend fun resolveForMachine(machine: Machine): String? {
        machine.photoUrl?.takeIf { it.isNotBlank() && !it.contains("key=") }?.let { return it }

        LearnedPhotoCache.getLearnedPhotoUri(machine.id)?.let { return it }

        if (LearnedPhotoCache.isKnownMissing(machine.id)) return null

        val deferred = inFlight.computeIfAbsent(machine.id) {
            resolverScope.async {
                try {
                    resolveAndLearnUncached(machine)
                } finally {
                    inFlight.remove(machine.id)
                }
            }
        }
        return deferred.await()
    }

    private suspend fun resolveAndLearnUncached(machine: Machine): String? {
        val result = GooglePlacePhotoResolver.resolvePhoto(
            storeName = machine.storeName,
            address = machine.address,
            latitude = machine.latitude,
            longitude = machine.longitude,
            machineId = machine.id,
        )

        return when (result) {
            is PlacePhotoResolveResult.RemoteStorageUrl -> {
                LearnedPhotoCache.saveRemotePhotoUrl(machine.id, result.url)
                result.url
            }

            is PlacePhotoResolveResult.ResourceName -> {
                val bytes = GooglePlacePhotoResolver.downloadPhotoBytesForResource(result.resourceName)
                    ?: return null
                val savedLocalUri = LearnedPhotoCache.saveLearnedPhoto(machine.id, bytes)
                // Synchronizacja do chmury w tle, bez blokowania wyświetlenia zdjęcia w UI
                resolverScope.launch {
                    LearnedPhotoCache.syncLearnedPhotoToSupabase(machine.id, bytes)
                }
                savedLocalUri
            }

            PlacePhotoResolveResult.ConfirmedNotFound -> {
                LearnedPhotoCache.markKnownMissing(machine.id)
                null
            }

            // Błąd sieci lub limit -> NIE zatruwamy 30-dniowego cache negatywnego
            PlacePhotoResolveResult.QuotaOrCircuitBlocked,
            PlacePhotoResolveResult.TransientError -> null
        }
    }

    /**
     * Pobiera bezpieczny, publiczny URL zdjęcia podglądu (Supabase Storage) bez żadnego klucza API w adresie.
     */
    suspend fun resolveProposalPreviewUrl(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
    ): String? {
        return when (
            val result = GooglePlacePhotoResolver.resolvePhoto(
                storeName = storeName,
                address = address,
                latitude = latitude,
                longitude = longitude,
                machineId = null,
            )
        ) {
            is PlacePhotoResolveResult.RemoteStorageUrl -> result.url
            else -> null
        }
    }
}
