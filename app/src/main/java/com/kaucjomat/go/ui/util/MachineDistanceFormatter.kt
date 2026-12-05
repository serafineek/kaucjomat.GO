package com.kaucjomat.go.ui.util

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private const val WALKING_METERS_PER_MINUTE = 80.0

/**
 * Formatuje dystans w metrach lub kilometrach w stylu polskim.
 */
fun formatDistanceMeters(distanceMeters: Int): String =
    if (distanceMeters < 1000) {
        "$distanceMeters m"
    } else {
        String.format(Locale.forLanguageTag("pl"), "%.1f km", distanceMeters / 1000.0)
    }

/**
 * Formatuje dystans do kaucjomatu wraz z szacowanym czasem dojścia pieszo.
 */
fun formatDistanceWithWalkTime(distanceMeters: Int?): String {
    if (distanceMeters == null) return "Odległość nieznana"

    val walkMinutes = max(1, (distanceMeters / WALKING_METERS_PER_MINUTE).roundToInt())
    return "${formatDistanceMeters(distanceMeters)} • $walkMinutes min pieszo"
}
