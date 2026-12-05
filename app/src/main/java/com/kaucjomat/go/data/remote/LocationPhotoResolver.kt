package com.kaucjomat.go.data.remote

/**
 * Wspólny resolver zdjęć kaucjomatu w kolejności:
 * 1) własne zdjęcie dodane przez użytkownika,
 * 2) zdjęcie lokalizacji z Google Places API (jeśli skonfigurowano `GOOGLE_PLACES_API_KEY`).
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

        return GooglePlacePhotoResolver.resolvePhotoUrl(
            storeName = storeName,
            address = address,
            latitude = latitude,
            longitude = longitude,
        )
    }
}
