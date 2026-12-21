package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.MachineTrafficRepository
import com.kaucjomat.go.domain.model.CommunityTrafficSnapshot
import com.kaucjomat.go.domain.model.TrafficDataSource
import com.kaucjomat.go.domain.model.TrafficLevel
import com.kaucjomat.go.domain.usecase.MachineTrafficEstimator
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class MachineTrafficEstimatorTest {

    private val warsaw = ZoneId.of("Europe/Warsaw")
    private val machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
        .first()
        .copy(storeName = "Biedronka", fillPct = 35)

    @Test
    fun `sobotnie poludnie ma wyraznie wyzsze szacowane oblezenie niz wtorkowy poranek`() {
        val tuesdayMorning = ZonedDateTime.of(2026, 12, 15, 8, 15, 0, 0, warsaw) // wtorek 08:15
        val saturdayNoon = ZonedDateTime.of(2026, 12, 19, 12, 30, 0, 0, warsaw)  // sobota 12:30

        val calm = MachineTrafficEstimator.estimate(machine, now = tuesdayMorning)
        val busy = MachineTrafficEstimator.estimate(machine, now = saturdayNoon)

        assertEquals(TrafficLevel.LOW, calm.level)
        assertEquals(TrafficLevel.HIGH, busy.level)
        assertTrue(busy.scorePct > calm.scorePct + 35)
        assertEquals(TrafficDataSource.TIME_OF_DAY_ESTIMATE, calm.source)
        assertEquals(15, calm.hourlyBars.size)
        assertTrue(calm.hourlyBars.single { it.isCurrentHour }.hour == 8)
        assertTrue(calm.sourceDisclosure.contains("nie śledzi", ignoreCase = true))
    }

    @Test
    fun `anonimowe dane spolecznosci przejmuja wage przy 5 i 20 zgloszeniach oraz wzmacniaja biezacy ruch`() {
        val wednesdayMorning = ZonedDateTime.of(2026, 12, 16, 9, 0, 0, 0, warsaw)

        val hybridSnapshot = CommunityTrafficSnapshot(
            totalSamples = 10,
            lastHourPackages = 20,
            hourlyActivity = mapOf(9 to 18, 17 to 6),
        )
        val hybrid = MachineTrafficEstimator.estimate(machine, hybridSnapshot, wednesdayMorning)
        assertEquals(TrafficDataSource.HYBRID_COMMUNITY, hybrid.source)

        val fullCommunitySnapshot = CommunityTrafficSnapshot(
            totalSamples = 28,
            lastHourPackages = 90,
            lastHourReports = 1,
            hourlyActivity = mapOf(9 to 30, 14 to 4),
        )
        val community = MachineTrafficEstimator.estimate(machine, fullCommunitySnapshot, wednesdayMorning)
        assertEquals(TrafficDataSource.COMMUNITY_DATA, community.source)
        assertEquals(TrafficLevel.HIGH, community.level)
        assertEquals(90, community.lastHourPackages)
        assertTrue(community.sourceDisclosure.contains("bez śledzenia", ignoreCase = true))
    }

    @Test
    fun `parser JSON z RPC odczytuje anonimowy agregat bez bledow`() {
        val raw = """
            {
              "total_samples": 24,
              "last_hour_packages": 42,
              "last_hour_reports": 1,
              "hourly_activity": { "8": 4, "17": 19, "18": 15 }
            }
        """.trimIndent()

        val parsed = MachineTrafficRepository.parseTrafficJson(Json.parseToJsonElement(raw))

        assertNotNull(parsed)
        assertEquals(24, parsed!!.totalSamples)
        assertEquals(42, parsed.lastHourPackages)
        assertEquals(1, parsed.lastHourReports)
        assertEquals(19, parsed.hourlyActivity[17])
    }
}
