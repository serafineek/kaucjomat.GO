package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.domain.model.MapFilter
import com.kaucjomat.go.domain.model.TravelMode
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.components.validateRegistrationPasswords
import com.kaucjomat.go.ui.screens.map.MapSessionState
import com.kaucjomat.go.ui.util.buildGoogleNavigationUriString
import com.kaucjomat.go.ui.util.buildMapsFallbackUrl
import com.kaucjomat.go.ui.util.formatDurationMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthAndMapSessionTest {

    @Test
    fun `validateRegistrationPasswords odrzuca krotkie, puste lub rozne hasla i akceptuje identyczne`() {
        assertNotNull(validateRegistrationPasswords("12345", "12345"))
        assertNotNull(validateRegistrationPasswords("haslo123", ""))
        assertNotNull(validateRegistrationPasswords("haslo123", "haslo124"))
        assertNull(validateRegistrationPasswords("haslo123", "haslo123"))
    }

    @Test
    fun `formatDurationMinutes formatuje minuty i godziny czytelnie po polsku`() {
        assertEquals("1 min", formatDurationMinutes(0))
        assertEquals("23 min", formatDurationMinutes(23))
        assertEquals("1 godz.", formatDurationMinutes(60))
        assertEquals("2 godz. 15 min", formatDurationMinutes(135))
    }

    @Test
    fun `zewnetrzna nawigacja Google Maps przekazuje poprawny tryb pieszo lub auto`() {
        val machine = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()

        assertTrue(buildGoogleNavigationUriString(machine, TravelMode.WALK).endsWith("&mode=w"))
        assertTrue(buildGoogleNavigationUriString(machine, TravelMode.DRIVE).endsWith("&mode=d"))
        assertTrue(buildMapsFallbackUrl(machine, TravelMode.WALK).contains("travelmode=walking"))
        assertTrue(buildMapsFallbackUrl(machine, TravelMode.DRIVE).contains("travelmode=driving"))
    }

    @Test
    fun `MapSessionState zachowuje filtr, zapytanie, wybrany automat i aktualizuje dane po edycji`() {
        val sample = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION)
        val first = sample.first()
        val state = MapSessionState(
            initialLocation = DEFAULT_USER_LOCATION,
            initialAreaMachines = sample,
            initialHasLoadedMachinesOnce = true,
        )

        state.searchQuery = "Biedronka"
        state.selectedFilter = MapFilter.WORKING
        state.selectedMachineId = first.id
        state.lastCameraZoom = 15.4

        val updated = first.copy(fillPct = 88, distanceMeters = null)
        state.applyMachineUpdate(updated)

        val stored = state.areaMachines.first { it.id == first.id }
        assertEquals(88, stored.fillPct)
        assertEquals(first.distanceMeters, stored.distanceMeters)
        assertEquals("Biedronka", state.searchQuery)
        assertEquals(first.id, state.selectedMachineId)
        assertEquals(15.4, state.lastCameraZoom)

        state.applyMachineDelete(first.id)
        assertNull(state.selectedMachineId)
        assertTrue(state.areaMachines.none { it.id == first.id })
    }
}
