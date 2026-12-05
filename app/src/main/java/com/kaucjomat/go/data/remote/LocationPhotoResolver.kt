package com.kaucjomat.go.data.remote

import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.domain.model.Machine

/**
 * Wspólny resolver zdjęć kaucjomatu w kolejności:
 * 1) własne lub już zapisane w Supabase zdjęcie (`machine.photoUrl`),
 * 2) nauczone zdjęcie zapisane lokalnie na dysku (`LearnedPhotoCache`),
 * 3) pobranie raz z Google Places API, zapisanie lokalnie i zsynchronizowanie do Supabase.
 */
object LocationPhotoResolver {

    suspend fun resolveForMachine(machine: Machine): String? {
        machine.photoUrl?.takeIf { it.isNotBlank() }?.let { return it }

        LearnedPhotoCache.getLearnedPhotoUri(machine.id)?.let { return it }

        val googleMediaUrl = GooglePlacePhotoResolver.resolvePhotoUrl(
            storeName = machine.storeName,
            address = machine.address,
            latitude = machine.latitude,
            longitude = machine.longitude,
        ) ?: return null

        val bytes = GooglePlacePhotoResolver.downloadPhotoBytes(googleMediaUrl)
            ?: return googleMediaUrl

        val savedLocalUri = LearnedPhotoCache.saveLearnedPhoto(machine.id, bytes)
        LearnedPhotoCache.syncLearnedPhotoToSupabase(machine.id, bytes)

        return savedLocalUri ?: googleMediaUrl
    }

    suspend fun resolvePhotoUrl(
        explicitPhotoUrl: String? = null,
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
    ): String? {
        explicitPhotoUrl?.takeIf { it.isNotBlank() }?.let { return it }

        return GooglePlacePhotoResolver.resolvePhotoUrl(
            storeName = storeName,
            address = address,
            latitude = latitude,
            longitude = longitude,
        )
    }
}
