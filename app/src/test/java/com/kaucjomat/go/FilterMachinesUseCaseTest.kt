package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.MapFilter
import com.kaucjomat.go.domain.usecase.buildSearchSuggestions
import com.kaucjomat.go.domain.usecase.filterMachines
import com.kaucjomat.go.domain.usecase.findNearestAvailableMachine
import com.kaucjomat.go.domain.usecase.sortMachinesAroundLocation
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterMachinesUseCaseTest {
    private val sample = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)

    @Test
    fun `wyszukiwanie po adresie lub nazwie zawęża wyniki`() {
        val result = filterMachines(sample, "rejtana", MapFilter.ALL)

        assertTrue(result.size >= 2)
        assertTrue(result.all { it.address.contains("rejtana", ignoreCase = true) })
        assertTrue(result.any { it.id == 4L })
    }

    @Test
    fun `filtr WORKING zostawia tylko sprawne automaty`() {
        val result = filterMachines(sample, "", MapFilter.WORKING)

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.status == MachineStatus.WORKING })
    }

    @Test
    fun `filtr NOT_FULL odrzuca zapelnione i uszkodzone`() {
        val result = filterMachines(sample, "", MapFilter.NOT_FULL)

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.fillPct < 80 && it.status != MachineStatus.FAULT })
    }

    @Test
    fun `filtr NEAREST zwraca punkty w zasiegu posortowane rosnaco`() {
        val result = filterMachines(sample, "", MapFilter.NEAREST)

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { (it.distanceMeters ?: Int.MAX_VALUE) <= 1_200 })
        val distances = result.mapNotNull { it.distanceMeters }
        assertTrue(distances.zipWithNext().all { (a, b) -> a <= b })
    }

    @Test
    fun `buildSearchSuggestions zwraca pusta liste dla krotkiego zapytania i ogranicza wyniki`() {
        assertTrue(buildSearchSuggestions(sample, "a").isEmpty())

        val suggestions = buildSearchSuggestions(sample, "rejtana", limit = 3)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.size <= 3)
        assertTrue(suggestions.all { it.address.contains("rejtana", ignoreCase = true) })
    }

    @Test
    fun `findNearestAvailableMachine wybiera najblizszy sprawny automat ponizej progu zapelnienia`() {
        val nearest = findNearestAvailableMachine(sample)
        assertTrue(nearest != null)
        assertEquals(MachineStatus.WORKING, nearest?.status)
        assertTrue((nearest?.fillPct ?: 100) < 80)

        val allAlmostFull = sample.filter { it.status == MachineStatus.WORKING }.map { it.copy(fillPct = 85) }
        val fallback = findNearestAvailableMachine(allAlmostFull)
        assertTrue(fallback != null)
        assertEquals(MachineStatus.WORKING, fallback?.status)
    }

    @Test
    fun `sortMachinesAroundLocation przelicza dystanse i sortuje wzgledem wskazanego obszaru`() {
        val target = sample.last()
        val reordered = sortMachinesAroundLocation(sample, target.latitude, target.longitude)

        assertEquals(target.id, reordered.first().id)
        assertEquals(0, reordered.first().distanceMeters)
        val distances = reordered.mapNotNull { it.distanceMeters }
        assertTrue(distances.zipWithNext().all { (a, b) -> a <= b })
    }
}
