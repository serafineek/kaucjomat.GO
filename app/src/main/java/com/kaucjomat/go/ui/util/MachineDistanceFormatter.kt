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
 * Formatuje czas trwania w minutach na zwięzłą postać po polsku (np. "14 min" lub "1 godz. 12 min").
 */
fun formatDurationMinutes(durationMinutes: Int): String {
    val safeMinutes = max(1, durationMinutes)
    if (safeMinutes < 60) return "$safeMinutes min"
    val hours = safeMinutes / 60
    val remMinutes = safeMinutes % 60
    return if (remMinutes == 0) {
        "$hours godz."
    } else {
        "$hours godz. $remMinutes min"
    }
}

/**
 * Formatuje dystans do kaucjomatu wraz z szacowanym czasem dojścia pieszo.
 */
fun formatDistanceWithWalkTime(distanceMeters: Int?): String {
    if (distanceMeters == null) return "Odległość nieznana"

    val walkMinutes = max(1, (distanceMeters / WALKING_METERS_PER_MINUTE).roundToInt())
    return "${formatDistanceMeters(distanceMeters)} • ${formatDurationMinutes(walkMinutes)} pieszo"
}
