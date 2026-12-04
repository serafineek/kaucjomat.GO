package com.kaucjomat.go

import com.kaucjomat.go.data.repository.SupabaseMachineRepository
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminMachineCrudTest {

    @Test
    fun createEditAndDeleteMachineWorksInDemoMode() = runBlocking {
        val repository = SupabaseMachineRepository()

        val createdResult = repository.upsertMachine(
            MachineUpsertInput(
                code = "#99",
                name = "Kaucjomat #99 • Test",
                storeName = "Test Market, ul. Nowa 1",
                address = "ul. Nowa 1",
                latitude = 50.04,
                longitude = 22.01,
                status = MachineStatus.WORKING,
                fillPct = 15,
                openingHours = "07:00-21:00",
                capacity = 600,
                photoUrl = "https://example.com/photo.jpg",
            ),
        )
        assertTrue(createdResult.isSuccess)
        val created = createdResult.getOrNull()
        assertNotNull(created)
        val createdId = created!!.id

        val updatedResult = repository.upsertMachine(
            MachineUpsertInput(
                id = createdId,
                code = "#99",
                name = "Kaucjomat #99 • Po edycji",
                storeName = "Test Market, ul. Nowa 1",
                address = "ul. Nowa 1A",
                latitude = 50.041,
                longitude = 22.012,
                status = MachineStatus.ALMOST_FULL,
                fillPct = 85,
                openingHours = "06:00-22:00",
                capacity = 700,
                photoUrl = "https://example.com/photo2.jpg",
            ),
        )
        assertTrue(updatedResult.isSuccess)
        val updated = updatedResult.getOrNull()
        assertEquals("ul. Nowa 1A", updated?.address)
        assertEquals(MachineStatus.ALMOST_FULL, updated?.status)
        assertEquals(700, updated?.capacity)

        val deleteResult = repository.deleteMachine(createdId)
        assertTrue(deleteResult.isSuccess)
        val remaining = repository.observeMachines(null).first().firstOrNull { it.id == createdId }
        assertNull(remaining)
    }

    @Test
    fun upsertRejectsInvalidInput() = runBlocking {
        val repository = SupabaseMachineRepository()

        val blankResult = repository.upsertMachine(
            MachineUpsertInput(
                code = "",
                name = "Nazwa",
                storeName = "Sklep",
                address = "Adres",
                latitude = 50.0,
                longitude = 22.0,
            ),
        )
        assertTrue(blankResult.isFailure)

        val invalidCoords = repository.upsertMachine(
            MachineUpsertInput(
                code = "#88",
                name = "Nazwa",
                storeName = "Sklep",
                address = "Adres",
                latitude = 150.0,
                longitude = 22.0,
            ),
        )
        assertTrue(invalidCoords.isFailure)
    }
}
