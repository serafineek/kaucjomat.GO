package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.SupabaseMachineProposalRepository
import com.kaucjomat.go.domain.model.ApplicationStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MachineProposalsTest {

    @Test
    fun sampleMachinesIncludesRzeszowAndTarnobrzegPointsWithPhotos() {
        val all = SampleMachines.withDistancesFrom(null)
        assertTrue(all.size >= 17)
        assertTrue(all.any { it.address.contains("Tarnobrzeg", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Rzeszów", ignoreCase = true) })
        assertTrue(all.all { !it.photoUrl.isNullOrBlank() })
    }

    @Test
    fun submitProposalRejectsNearbyDuplicateAndApproveAddsMachineToMap() = runBlocking {
        val repository = SupabaseMachineProposalRepository()

        val duplicate = repository.submitProposal(
            storeName = "Biedronka Duplikat",
            address = "ul. Rejtana 25",
            latitude = 50.0308,
            longitude = 22.0165,
        )
        assertTrue(duplicate.isFailure)

        val submitted = repository.submitProposal(
            storeName = "Społem Rzeszów",
            address = "ul. Grunwaldzka 20, Rzeszów",
            latitude = 50.0378,
            longitude = 22.0012,
            note = "Automat przy wejściu głównym",
        )
        assertTrue(submitted.isSuccess)
        val createdId = submitted.getOrThrow().id

        val approved = repository.reviewProposal(createdId, approved = true)
        assertTrue(approved.isSuccess)
        assertEquals(ApplicationStatus.APPROVED, approved.getOrThrow().status)
        assertTrue(SampleMachines.withDistancesFrom(null).any { it.address.contains("Grunwaldzka 20") })
    }
}
