package com.kaucjomat.go.data.remote

/**
 * Wspólny resolver zdjęć kaucjomatu w kolejności:
 * 1) własne zdjęcie dodane przez użytkownika,
 * 2) Google Places API (jeśli skonfigurowano klucz),
 * 3) darmowe otwarte zdjęcia ulicy KartaView (bez klucza API).
 */
object LocationPhotoResolver {

    suspend fun resolvePhotoUrl(
        explicitPhotoUrl: String? = null,
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
    ): String? {
        explicitPhotoUrl?.takeIf { it.isNotBlank() }?.let { return it }

        GooglePlacePhotoResolver.resolvePhotoUrl(
            storeName = storeName,
            address = address,
            latitude = latitude,
            longitude = longitude,
        )?.let { return it }

        return KartaViewPhotoResolver.resolvePhotoUrl(
            latitude = latitude,
            longitude = longitude,
        )
    }
}
