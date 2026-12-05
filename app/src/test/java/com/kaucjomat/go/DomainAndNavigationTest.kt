package com.kaucjomat.go

import com.kaucjomat.go.data.remote.dto.StoreApplicationDto
import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.ui.navigation.AppRoutes
import com.kaucjomat.go.ui.navigation.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class DomainAndNavigationTest {

    @Test
    fun topLevelDestinationsAndSubRoutesAreDistinctAndValid() {
        val topRoutes = TopLevelDestination.entries.map { it.route }
        assertEquals(3, topRoutes.distinct().size)

        assertEquals("machine/11", AppRoutes.machineDetails(11L))
        val subRoutes = listOf(
            AppRoutes.MACHINE_DETAILS,
            AppRoutes.STORE_APPLICATION,
            AppRoutes.STORE_DASHBOARD,
            AppRoutes.ADMIN_REQUESTS,
            AppRoutes.ADMIN_MACHINES,
        )
        assertEquals(subRoutes.size, subRoutes.distinct().size)
    }

    @Test
    fun userSessionInitialsHandlesMultiWordAndBlankNames() {
        assertEquals("MK", UserSession(displayName = "Mateusz Kowalski").initials)
        assertEquals("G", UserSession(displayName = "Gość").initials)
        assertEquals("KG", UserSession(displayName = "   ").initials)
    }

    @Test
    fun storeApplicationDtoMapsStatusAndDateCleanly() {
        val dto = StoreApplicationDto(
            id = 5L,
            machineId = 19L,
            storeName = "Kaufland Markety",
            nip = "899-236-72-73",
            status = "approved",
            createdAt = "2026-12-05T14:20:00Z",
        )

        val domain = dto.toDomain()
        assertEquals(ApplicationStatus.APPROVED, domain.status)
        assertEquals("2026-12-05", domain.createdAtLabel)
        assertEquals(ApplicationStatus.PENDING, ApplicationStatus.fromDbValue("unknown"))
    }
}
