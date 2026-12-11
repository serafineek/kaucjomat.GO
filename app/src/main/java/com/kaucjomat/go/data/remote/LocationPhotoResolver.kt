package com.kaucjomat.go.data.remote

import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.domain.model.Machine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import java.util.concurrent.ConcurrentHashMap

/**
 * Rozwiązane zdjęcie kaucjomatu wraz z informacją, czy jest to podgląd okolicy z Mapillary (CC BY-SA).
 */
data class ResolvedMachinePhoto(
    val url: String? = null,
    val isMapillaryPreview: Boolean = false,
    val attribution: String? = null,
)

/**
 * Rozwiązuje adres zdjęcia dla kaucjomatu w 3-stopniowej hierarchii:
 * 1. Zatwierdzone zdjęcie z bazy Supabase (`machine.photoUrl` - społeczność / admin),
 * 2. Zapisane lokalnie zdjęcie w cache urządzenia,
 * 3. Legalny podgląd okolicy z Mapillary (CC BY-SA 4.0) przez Edge Function `resolve-place-photo`
 *    (wyłącznie jako fallback, bez trwałego kopiowania do bazy).
 */
object LocationPhotoResolver {

    private val resolverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<Long, Deferred<ResolvedMachinePhoto>>()

    suspend fun resolveForMachine(machine: Machine): String? =
        resolvePhotoDetailsForMachine(machine).url

    suspend fun resolvePhotoDetailsForMachine(machine: Machine): ResolvedMachinePhoto {
        machine.photoUrl?.takeIf { it.isNotBlank() && !it.contains("key=") }?.let {
            return ResolvedMachinePhoto(url = it, isMapillaryPreview = false, attribution = null)
        }

        LearnedPhotoCache.getLearnedPhotoUri(machine.id)?.let {
            return ResolvedMachinePhoto(url = it, isMapillaryPreview = false, attribution = null)
        }

        if (LearnedPhotoCache.isKnownMissing(machine.id)) {
            return ResolvedMachinePhoto()
        }

        val deferred = inFlight.computeIfAbsent(machine.id) {
            resolverScope.async {
                try {
                    resolveUncached(machine)
                } finally {
                    inFlight.remove(machine.id)
                }
            }
        }
        return deferred.await()
    }

    private suspend fun resolveUncached(machine: Machine): ResolvedMachinePhoto {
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
                ResolvedMachinePhoto(url = result.url, isMapillaryPreview = false, attribution = null)
            }

            is PlacePhotoResolveResult.MapillaryStreetViewUrl -> {
                // Podgląd ulicy z Mapillary jest trzymany wyłącznie tymczasowo w pamięci (bez nadpisywania bazy)
                ResolvedMachinePhoto(
                    url = result.url,
                    isMapillaryPreview = true,
                    attribution = result.attribution,
                )
            }

            PlacePhotoResolveResult.ConfirmedNotFound -> {
                LearnedPhotoCache.markKnownMissing(machine.id)
                ResolvedMachinePhoto()
            }

            is PlacePhotoResolveResult.ResourceName,
            PlacePhotoResolveResult.QuotaOrCircuitBlocked,
            PlacePhotoResolveResult.TransientError -> ResolvedMachinePhoto()
        }
    }

    /**
     * Pobiera opcjonalny podgląd okolicy (Mapillary CC BY-SA) dla formularza propozycji nowego punktu.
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
            is PlacePhotoResolveResult.MapillaryStreetViewUrl -> result.url
            else -> null
        }
    }
}
