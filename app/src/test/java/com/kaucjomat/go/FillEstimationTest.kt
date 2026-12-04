package com.kaucjomat.go

import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.usecase.deriveStatusFromFillPct
import com.kaucjomat.go.domain.usecase.estimateNewFillPct
import org.junit.Assert.assertEquals
import org.junit.Test

class FillEstimationTest {
    @Test
    fun `estimateNewFillPct zwieksza zapelnienie proporcjonalnie i nie przekracza 100`() {
        assertEquals(38, estimateNewFillPct(currentFillPct = 32, addedItems = 30, capacity = 500))
        assertEquals(100, estimateNewFillPct(currentFillPct = 95, addedItems = 50, capacity = 500))
        assertEquals(11, estimateNewFillPct(currentFillPct = 10, addedItems = 1, capacity = 500))
    }

    @Test
    fun `deriveStatusFromFillPct aktualizuje prog 80 i 100 procent bez nadpisywania awarii`() {
        assertEquals(MachineStatus.WORKING, deriveStatusFromFillPct(MachineStatus.WORKING, 79))
        assertEquals(MachineStatus.ALMOST_FULL, deriveStatusFromFillPct(MachineStatus.WORKING, 80))
        assertEquals(MachineStatus.FULL, deriveStatusFromFillPct(MachineStatus.ALMOST_FULL, 100))
        assertEquals(MachineStatus.FAULT, deriveStatusFromFillPct(MachineStatus.FAULT, 20))
    }
}
