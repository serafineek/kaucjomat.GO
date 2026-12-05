package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.SupabaseStoreAlertRepository
import com.kaucjomat.go.domain.model.ReportType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreAlertsTest {

    @Test
    fun reportAndEmptyUpdateStoreAlertsHistory() = runBlocking {
        val repository = SupabaseStoreAlertRepository()

        SampleMachines.applyReport(machineId = 7L, type = ReportType.FULL)
        val afterReport = repository.observeAlerts(7L).first()
        assertTrue(afterReport.any { !it.isResolved && it.title.contains("pełny", ignoreCase = true) })

        SampleMachines.markMachineEmptied(7L)
        val afterEmpty = repository.observeAlerts(7L).first()
        assertTrue(afterEmpty.none { !it.isResolved })
        assertTrue(afterEmpty.any { it.isResolved && it.title.contains("opróżniony", ignoreCase = true) })
    }

    @Test
    fun pushEnabledPreferenceTogglesCleanly() = runBlocking {
        val repository = SupabaseStoreAlertRepository()

        repository.setPushEnabled(false)
        assertFalse(repository.observePushEnabled().first())

        repository.setPushEnabled(true)
        assertEquals(true, repository.observePushEnabled().first())
    }
}
