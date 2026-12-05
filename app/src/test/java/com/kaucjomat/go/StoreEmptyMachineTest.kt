package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.SupabaseMachineRepository
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreEmptyMachineTest {

    @Test
    fun markMachineEmptiedResetsFillToZeroAndStatusToWorking() = runBlocking {
        val repository = SupabaseMachineRepository()
        SampleMachines.applyReport(machineId = 19L, type = ReportType.FULL)
        val fullBefore = repository.observeMachines(null).first().first { it.id == 19L }
        assertEquals(100, fullBefore.fillPct)
        assertEquals(MachineStatus.FULL, fullBefore.status)

        val result = repository.markMachineEmptied(19L)

        assertTrue(result.isSuccess)
        val emptied = result.getOrThrow()
        assertEquals(0, emptied.fillPct)
        assertEquals(MachineStatus.WORKING, emptied.status)

        val observedAfter = repository.observeMachines(null).first().first { it.id == 19L }
        assertEquals(0, observedAfter.fillPct)
        assertEquals(MachineStatus.WORKING, observedAfter.status)
    }

    @Test
    fun markUnknownMachineEmptiedReturnsFailure() = runBlocking {
        val repository = SupabaseMachineRepository()

        val result = repository.markMachineEmptied(888_888L)

        assertTrue(result.isFailure)
    }
}
