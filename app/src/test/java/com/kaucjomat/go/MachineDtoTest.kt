package com.kaucjomat.go

import com.kaucjomat.go.data.remote.dto.MachineDto
import com.kaucjomat.go.domain.model.MachineStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class MachineDtoTest {
    @Test
    fun `toDomain mapuje pola z Supabase i ogranicza fillPct do 0-100`() {
        val dto = MachineDto(
            id = 4L,
            code = "#04",
            name = "Kaucjomat #04 • Biedronka",
            storeName = "Biedronka, ul. Rejtana 25",
            address = "ul. Rejtana 25",
            latitude = 50.0308,
            longitude = 22.0165,
            status = "almost",
            fillPct = 115,
            ratingAvg = 4.8,
            ratingCount = 2,
            openingHours = "06:00-22:00",
            photoUrl = "https://example.com/photo.jpg",
            distanceMeters = 349.6,
        )

        val domain = dto.toDomain()

        assertEquals(4L, domain.id)
        assertEquals(MachineStatus.ALMOST_FULL, domain.status)
        assertEquals(100, domain.fillPct)
        assertEquals(350, domain.distanceMeters)
        assertEquals("https://example.com/photo.jpg", domain.photoUrl)
    }

    @Test
    fun `fromDbValue zwraca WORKING dla nieznanej wartosci`() {
        assertEquals(MachineStatus.WORKING, MachineStatus.fromDbValue("nieznany"))
        assertEquals(MachineStatus.FAULT, MachineStatus.fromDbValue("fault"))
        assertEquals(MachineStatus.FULL, MachineStatus.fromDbValue("full"))
    }
}
