package com.kaucjomat.go

import com.kaucjomat.go.data.remote.StoreOverflowNotifier
import com.kaucjomat.go.data.remote.SupabaseOverflowNotifier
import com.kaucjomat.go.data.repository.SupabaseReportRepository
import com.kaucjomat.go.domain.model.ReportType
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PushOverflowDispatchTest {

    @Test
    fun fullReportTriggersOverflowNotifierWhileFaultReportDoesNot() = runBlocking {
        val triggeredCalls = mutableListOf<Pair<Long, String?>>()
        val fakeNotifier = StoreOverflowNotifier { machineId, note ->
            triggeredCalls += machineId to note
        }
        val repository = SupabaseReportRepository(overflowNotifier = fakeNotifier)

        val faultResult = repository.submitReport(machineId = 4L, type = ReportType.FAULT, note = "Zacięta taśma")
        assertTrue(faultResult.isSuccess)
        assertTrue(triggeredCalls.isEmpty())

        val fullResult = repository.submitReport(machineId = 11L, type = ReportType.FULL, note = "Kosz pełny")
        assertTrue(fullResult.isSuccess)
        assertEquals(listOf(11L to "Kosz pełny"), triggeredCalls)
    }

    @Test
    fun buildOverflowPayloadFormatsExpectedJson() {
        val raw = SupabaseOverflowNotifier.buildOverflowPayload(machineId = 19L, note = "  ")
        val json = Json.parseToJsonElement(raw).jsonObject
        assertEquals("19", json["machine_id"]?.jsonPrimitive?.content)
        assertEquals("Kaucjomat pełny – wymagana obsługa", json["title"]?.jsonPrimitive?.content)
        assertTrue(json["message"]?.jsonPrimitive?.content?.isNotBlank() == true)
    }
}
