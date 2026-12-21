package com.kaucjomat.go.domain.usecase

import com.kaucjomat.go.domain.model.CommunityTrafficSnapshot
import com.kaucjomat.go.domain.model.HourlyTrafficBar
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.MachineTrafficSummary
import com.kaucjomat.go.domain.model.TrafficDataSource
import com.kaucjomat.go.domain.model.TrafficLevel
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.roundToInt

private const val FIRST_CHART_HOUR = 7
private const val LAST_CHART_HOUR = 21
private val WARSAW_ZONE: ZoneId = ZoneId.of("Europe/Warsaw")

/**
 * Wyznacza orientacyjne oblężenie punktu (7:00-21:00) w 100% prywatnie i legalnie:
 * - bez śledzenia GPS w tle i bez zewnętrznych płatnych/scrapowanych baz,
 * - na bazie typowego rytmu handlowego w Polsce oraz (gdy dostępne) anonimowych,
 *   zbiorczych statystyk zgłoszeń społeczności z własnej bazy aplikacji.
 */
object MachineTrafficEstimator {

    fun estimate(
        machine: Machine,
        communitySnapshot: CommunityTrafficSnapshot? = null,
        now: ZonedDateTime = ZonedDateTime.now(WARSAW_ZONE),
    ): MachineTrafficSummary {
        val dayOfWeek = now.dayOfWeek
        val currentHour = now.hour
        val baseline = buildBaselineCurve(dayOfWeek, machine.storeName)

        val snapshot = communitySnapshot ?: CommunityTrafficSnapshot()
        val totalSamples = snapshot.totalSamples.coerceAtLeast(0)
        val source = when {
            totalSamples >= 20 && snapshot.hourlyActivity.isNotEmpty() -> TrafficDataSource.COMMUNITY_DATA
            totalSamples >= 5 && snapshot.hourlyActivity.isNotEmpty() -> TrafficDataSource.HYBRID_COMMUNITY
            else -> TrafficDataSource.TIME_OF_DAY_ESTIMATE
        }

        val communityWeight = when (source) {
            TrafficDataSource.TIME_OF_DAY_ESTIMATE -> 0.0
            TrafficDataSource.HYBRID_COMMUNITY -> ((totalSamples - 4) / 16.0).coerceIn(0.25, 0.70)
            TrafficDataSource.COMMUNITY_DATA -> 0.85
        }

        val maxCommunityScore = (snapshot.hourlyActivity.values.maxOrNull() ?: 0).coerceAtLeast(1)
        val mergedScores = LinkedHashMap<Int, Float>(LAST_CHART_HOUR - FIRST_CHART_HOUR + 1)

        for (h in FIRST_CHART_HOUR..LAST_CHART_HOUR) {
            val baseVal = baseline[h] ?: 0.25f
            val blended = if (communityWeight > 0.0) {
                val commRaw = (snapshot.hourlyActivity[h] ?: 0).toFloat() / maxCommunityScore.toFloat()
                // Delikatna podłoga 0.10, żeby słupki godzin o małym ruchu były czytelne
                val commNormalized = (0.10f + commRaw * 0.90f).coerceIn(0.10f, 1.0f)
                (baseVal * (1.0 - communityWeight) + commNormalized * communityWeight).toFloat()
            } else {
                baseVal
            }
            mergedScores[h] = blended.coerceIn(0.10f, 1.0f)
        }

        // Sygnał bieżący: jeśli w ostatniej godzinie oddano dużo opakowań lub zgłoszono przepełnienie
        val currentChartHour = currentHour.coerceIn(FIRST_CHART_HOUR, LAST_CHART_HOUR)
        var currentScore = mergedScores[currentChartHour] ?: 0.25f
        if (currentHour in FIRST_CHART_HOUR..LAST_CHART_HOUR) {
            val livePackagesBoost = when {
                snapshot.lastHourPackages >= 80 -> 0.30f
                snapshot.lastHourPackages >= 35 -> 0.18f
                snapshot.lastHourPackages >= 15 -> 0.08f
                else -> 0.0f
            }
            val liveReportsBoost = if (snapshot.lastHourReports > 0) 0.15f else 0.0f
            val fillBoost = if (machine.fillPct >= 85 || machine.status == MachineStatus.FULL) 0.12f else 0.0f
            currentScore = (currentScore + livePackagesBoost + liveReportsBoost + fillBoost).coerceIn(0.10f, 1.0f)
            mergedScores[currentChartHour] = currentScore
        } else {
            // Poza typowymi godzinami handlowymi (noc)
            currentScore = 0.12f
        }

        val scorePct = (currentScore * 100f).roundToInt().coerceIn(5, 100)
        val level = when {
            scorePct >= 68 -> TrafficLevel.HIGH
            scorePct >= 38 -> TrafficLevel.MEDIUM
            else -> TrafficLevel.LOW
        }

        val hourlyBars = (FIRST_CHART_HOUR..LAST_CHART_HOUR).map { h ->
            HourlyTrafficBar(
                hour = h,
                level = mergedScores[h] ?: 0.15f,
                isCurrentHour = h == currentHour,
            )
        }

        val headline = when {
            machine.status == MachineStatus.FULL -> "Automat zgłoszony jako pełny - warto wybrać sąsiedni punkt"
            machine.status == MachineStatus.FAULT -> "Zgłoszona usterka - sprawdź sprawny automat w pobliżu"
            currentHour !in FIRST_CHART_HOUR..LAST_CHART_HOUR -> "Poza głównymi godzinami handlu - sprawdź godziny otwarcia"
            level == TrafficLevel.HIGH -> "Godziny szczytu - większe ryzyko szybkiego zapełnienia"
            level == TrafficLevel.MEDIUM -> "Umiarkowane oblężenie - dobry moment na zwrot opakowań"
            else -> "Spokojna pora - niskie ryzyko kolejki i przepełnienia"
        }

        val bestHoursLabel = computeBestQuietWindowLabel(mergedScores)

        val sourceDisclosure = when (source) {
            TrafficDataSource.TIME_OF_DAY_ESTIMATE ->
                "Szacunek orientacyjny wg pory dnia - aplikacja nie śledzi lokalizacji użytkowników."
            TrafficDataSource.HYBRID_COMMUNITY ->
                "Pora dnia + anonimowe statystyki zgłoszeń ($totalSamples wpisów z 30 dni) - bez śledzenia użytkowników."
            TrafficDataSource.COMMUNITY_DATA ->
                "Anonimowe statystyki zgłoszeń społeczności ($totalSamples wpisów z 30 dni) - bez śledzenia użytkowników."
        }

        return MachineTrafficSummary(
            level = level,
            scorePct = scorePct,
            hourlyBars = hourlyBars,
            source = source,
            headline = headline,
            bestHoursLabel = bestHoursLabel,
            lastHourPackages = snapshot.lastHourPackages.coerceAtLeast(0),
            totalSamples = totalSamples,
            sourceDisclosure = sourceDisclosure,
        )
    }

    private fun buildBaselineCurve(
        dayOfWeek: DayOfWeek,
        storeName: String,
    ): Map<Int, Float> {
        val rawCurve = when (dayOfWeek) {
            DayOfWeek.SATURDAY -> mapOf(
                7 to 0.22f, 8 to 0.34f, 9 to 0.52f, 10 to 0.72f, 11 to 0.84f,
                12 to 0.88f, 13 to 0.86f, 14 to 0.80f, 15 to 0.74f, 16 to 0.68f,
                17 to 0.60f, 18 to 0.48f, 19 to 0.36f, 20 to 0.26f, 21 to 0.18f,
            )
            DayOfWeek.FRIDAY -> mapOf(
                7 to 0.18f, 8 to 0.24f, 9 to 0.30f, 10 to 0.38f, 11 to 0.44f,
                12 to 0.48f, 13 to 0.50f, 14 to 0.56f, 15 to 0.70f, 16 to 0.84f,
                17 to 0.90f, 18 to 0.86f, 19 to 0.74f, 20 to 0.54f, 21 to 0.32f,
            )
            DayOfWeek.SUNDAY -> mapOf(
                7 to 0.12f, 8 to 0.14f, 9 to 0.18f, 10 to 0.24f, 11 to 0.28f,
                12 to 0.32f, 13 to 0.32f, 14 to 0.30f, 15 to 0.28f, 16 to 0.26f,
                17 to 0.24f, 18 to 0.22f, 19 to 0.18f, 20 to 0.15f, 21 to 0.12f,
            )
            else -> mapOf(
                7 to 0.16f, 8 to 0.22f, 9 to 0.28f, 10 to 0.34f, 11 to 0.38f,
                12 to 0.44f, 13 to 0.46f, 14 to 0.48f, 15 to 0.60f, 16 to 0.74f,
                17 to 0.82f, 18 to 0.76f, 19 to 0.58f, 20 to 0.38f, 21 to 0.22f,
            )
        }

        // Delikatna korekta skali dla dużych dyskontów/hipermarketów vs mniejszych punktów
        val normalizedName = storeName.lowercase()
        val isLargeFormat = normalizedName.contains("kaufland") ||
            normalizedName.contains("auchan") ||
            normalizedName.contains("carrefour") ||
            normalizedName.contains("lidl") ||
            normalizedName.contains("biedronka")
        val factor = if (isLargeFormat) 1.05f else 0.92f
        return rawCurve.mapValues { (_, v) -> (v * factor).coerceIn(0.12f, 0.96f) }
    }

    private fun computeBestQuietWindowLabel(scores: Map<Int, Float>): String {
        var bestStart = 8
        var bestAvg = Float.MAX_VALUE
        // Szukamy najspokojniejszego 3-godzinnego okna w typowych godzinach otwarcia 8:00-20:00
        for (start in 8..17) {
            val avg = ((scores[start] ?: 0.5f) + (scores[start + 1] ?: 0.5f) + (scores[start + 2] ?: 0.5f)) / 3f
            if (avg < bestAvg) {
                bestAvg = avg
                bestStart = start
            }
        }
        return "Najspokojniej zwykle: $bestStart:00-${bestStart + 3}:00"
    }
}
