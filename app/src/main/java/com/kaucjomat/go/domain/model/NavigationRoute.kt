package com.kaucjomat.go.domain.model

/**
 * Tryb wyznaczania trasy do kaucjomatu w nawigacji wbudowanej.
 */
enum class TravelMode(
    val osrmProfile: String,
    val label: String,
) {
    WALK("foot", "Pieszo"),
    DRIVE("driving", "Auto"),
}

/**
 * Punkt geograficzny na trasie prowadzenia do kaucjomatu.
 */
data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
)

/**
 * Aktywna trasa prowadzenia wewnątrz mapy MapLibre aplikacji.
 */
data class ActiveNavigationRoute(
    val targetMachine: Machine,
    val travelMode: TravelMode,
    val points: List<RoutePoint>,
    val distanceMeters: Int,
    val durationMinutes: Int,
    val isFallbackLine: Boolean = false,
)
