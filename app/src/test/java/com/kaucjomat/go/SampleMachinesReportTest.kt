package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.ReportType
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import org.junit.Assert.assertEquals
import org.junit.Test

class SampleMachinesReportTest {
    @Test
    fun `applyReport FULL ustawia status FULL oraz 100 procent zapelnienia`() {
        SampleMachines.applyReport(19L, ReportType.FULL)

        val updated = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
            .first { it.id == 19L }

        assertEquals(MachineStatus.FULL, updated.status)
        assertEquals(100, updated.fillPct)
    }
}
