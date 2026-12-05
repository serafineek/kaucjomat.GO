package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.SampleStoreStats
import com.kaucjomat.go.data.remote.dto.HourlyBucketDto
import com.kaucjomat.go.data.remote.dto.StoreMachineStatsDto
import com.kaucjomat.go.data.repository.SupabaseStoreStatsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreStatsTest {

    @Test
    fun loadStoreStatsIncludesReturnsLoggedInDemoMode() = runBlocking {
        val repository = SupabaseStoreStatsRepository()
        val before = repository.loadStoreStats(machineId = 4L).getOrThrow()

        SampleMachines.recordPackageReturn(machineId = 4L, itemsCount = 24)

        val after = repository.loadStoreStats(machineId = 4L).getOrThrow()
        assertEquals(before.todayCount + 24, after.todayCount)
        assertEquals(before.monthCount + 24, after.monthCount)
        assertEquals(6, after.hourlyBuckets.size)
        assertTrue(after.hourlyBuckets.any { it.isPeak })
    }

    @Test
    fun dtoMarksPeakBucketsProperly() {
        val dto = StoreMachineStatsDto(
            machineId = 11L,
            todayCount = 200,
            monthCount = 4200,
            avgEmptyingMinutes = 12,
            hourlyBuckets = listOf(
                HourlyBucketDto("08:00", 20),
                HourlyBucketDto("14:00", 90),
                HourlyBucketDto("17:00", 100),
                HourlyBucketDto("21:00", 15),
            ),
        )

        val domain = dto.toDomain()
        assertEquals("17:00", domain.peakHourLabel)
        assertTrue(domain.hourlyBuckets[1].isPeak)
        assertTrue(domain.hourlyBuckets[2].isPeak)
        assertEquals(false, domain.hourlyBuckets[0].isPeak)
    }

    @Test
    fun resolveSlotLabelMapsHoursToSixDisplayBuckets() {
        assertEquals("08:00", SampleStoreStats.resolveSlotLabel(8))
        assertEquals("11:00", SampleStoreStats.resolveSlotLabel(11))
        assertEquals("14:00", SampleStoreStats.resolveSlotLabel(14))
        assertEquals("17:00", SampleStoreStats.resolveSlotLabel(17))
        assertEquals("19:00", SampleStoreStats.resolveSlotLabel(18))
        assertEquals("21:00", SampleStoreStats.resolveSlotLabel(22))
    }
}
