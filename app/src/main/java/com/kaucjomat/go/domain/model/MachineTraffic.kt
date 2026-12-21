package com.kaucjomat.go.domain.model

/**
 * Orientacyjny poziom oblężenia kaucjomatu wyznaczany bez śledzenia lokalizacji użytkowników.
 */
enum class TrafficLevel(
    val label: String,
    val compactLabel: String,
) {
    LOW(label = "Spokojnie", compactLabel = "Spokojnie"),
    MEDIUM(label = "Umiarkowanie", compactLabel = "Umiarkowany"),
    HIGH(label = "Duży ruch", compactLabel = "Szczyt"),
}

/**
 * Źródło danych użyte do wyznaczenia orientacyjnego oblężenia punktu.
 */
enum class TrafficDataSource {
    TIME_OF_DAY_ESTIMATE,
    HYBRID_COMMUNITY,
    COMMUNITY_DATA,
}

/**
 * Pojedynczy słupek wykresu godzinowego (7:00-21:00).
 */
data class HourlyTrafficBar(
    val hour: Int,
    val level: Float,
    val isCurrentHour: Boolean,
)

/**
 * W pełni anonimowy agregat aktywności dla konkretnego punktu z ostatnich 30 dni (bez user_id ani GPS).
 */
data class CommunityTrafficSnapshot(
    val totalSamples: Int = 0,
    val lastHourPackages: Int = 0,
    val lastHourReports: Int = 0,
    val hourlyActivity: Map<Int, Int> = emptyMap(),
)

/**
 * Gotowe podsumowanie orientacyjnego oblężenia punktu do wyświetlenia w podglądzie i szczegółach.
 */
data class MachineTrafficSummary(
    val level: TrafficLevel,
    val scorePct: Int,
    val hourlyBars: List<HourlyTrafficBar>,
    val source: TrafficDataSource,
    val headline: String,
    val bestHoursLabel: String,
    val lastHourPackages: Int,
    val totalSamples: Int,
    val sourceDisclosure: String,
)
