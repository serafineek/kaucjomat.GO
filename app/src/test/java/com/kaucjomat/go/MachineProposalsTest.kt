package com.kaucjomat.go

import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.GooglePlacePhotoResolver
import com.kaucjomat.go.data.remote.LocationPhotoResolver
import com.kaucjomat.go.data.repository.SupabaseMachineProposalRepository
import com.kaucjomat.go.domain.model.ApplicationStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MachineProposalsTest {

    @Test
    fun sampleMachinesCoversWholePodkarpacieAcrossRegion() {
        val all = SampleMachines.withDistancesFrom(null)
        assertTrue(all.size >= 1000)
        assertTrue(all.any { it.address.contains("Tarnobrzeg", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Stalowa Wola", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Mielec", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Krosno", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Przemyśl", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Sanok", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Ustrzyki Dolne", ignoreCase = true) })
        assertTrue(all.any { it.address.contains("Dukla", ignoreCase = true) })
    }

    @Test
    fun submitProposalRejectsNearbyDuplicateAndApproveAddsMachineWithPhotoToMap() = runBlocking {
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
            photoUrl = "https://example.com/spolem.jpg",
        )
        assertTrue(submitted.isSuccess)
        val createdId = submitted.getOrThrow().id

        val approved = repository.reviewProposal(createdId, approved = true)
        assertTrue(approved.isSuccess)
        assertEquals(ApplicationStatus.APPROVED, approved.getOrThrow().status)
        val addedMachine = SampleMachines.withDistancesFrom(null).firstOrNull {
            it.address.contains("Grunwaldzka 20")
        }
        assertEquals("https://example.com/spolem.jpg", addedMachine?.photoUrl)
    }

    @Test
    fun googlePlacePhotoResolverExtractsValidatedResourceNameWithoutKey() {
        val sampleResponse = """
            {
              "places": [
                {
                  "photos": [
                    { "name": "places/ChIJ123/photos/AUjq9j" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val resourceName = GooglePlacePhotoResolver.extractPhotoResourceName(sampleResponse)
        assertEquals("places/ChIJ123/photos/AUjq9j", resourceName)
        assertNull(GooglePlacePhotoResolver.extractPhotoResourceName("{}"))

        val traversalResponse = """{"places":[{"photos":[{"name":"places/../secret/photos/abc"}]}]}"""
        assertNull(GooglePlacePhotoResolver.extractPhotoResourceName(traversalResponse))
    }

    @Test
    fun locationPhotoResolverReturnsExistingMachinePhotoWithoutRemoteLookup() = runBlocking {
        val machineWithPhoto = SampleMachines.withDistancesFrom(null).first()
            .copy(photoUrl = "https://cdn.example.com/learned/machine.jpg")

        val resolved = LocationPhotoResolver.resolveForMachine(machineWithPhoto)
        assertEquals("https://cdn.example.com/learned/machine.jpg", resolved)
    }

    @Test
    fun sampleMachinesCoversWholePolandWithoutPreloadedPhotos() {
        val all = SampleMachines.withDistancesFrom(null)
        val seedMachines = all.filter { it.id < 100_000L }
        assertTrue(seedMachines.size >= 15_000)
        assertTrue(seedMachines.all { it.photoUrl == null })
        for (city in listOf("Warszawa", "Kraków", "Gdańsk", "Wrocław", "Poznań", "Szczecin", "Katowice", "Białystok", "Rzeszów")) {
            assertTrue("Missing city $city", all.any { it.address.contains(city, ignoreCase = true) })
        }
    }

    @Test
    fun googlePlacePhotoResolverEnforcesDailyQuotaAndCircuitBreaker() {
        GooglePlacePhotoResolver.resetQuotaStateForTests()
        val baseTime = 1_700_000_000_000L

        repeat(GooglePlacePhotoResolver.MAX_DAILY_REQUESTS) { idx ->
            assertTrue("Slot $idx should be allowed", GooglePlacePhotoResolver.tryAcquireQuotaSlot(baseTime + idx * 1_000L))
        }
        assertFalse(
            "Call exceeding daily quota must be rejected",
            GooglePlacePhotoResolver.tryAcquireQuotaSlot(baseTime + 60_000L),
        )

        val nextDay = baseTime + GooglePlacePhotoResolver.DAY_MS + 1_000L
        assertTrue("Daily window should reset after 24h", GooglePlacePhotoResolver.tryAcquireQuotaSlot(nextDay))

        GooglePlacePhotoResolver.tripQuotaCircuitBreaker(nextDay)
        assertFalse("Circuit breaker must block calls for 24h", GooglePlacePhotoResolver.tryAcquireQuotaSlot(nextDay + 5_000L))
        GooglePlacePhotoResolver.resetQuotaStateForTests()
    }

    @Test
    fun locationPhotoResolverSkipsKnownMissingMachines() = runBlocking {
        val machine = SampleMachines.withDistancesFrom(null).last().copy(photoUrl = null)
        LearnedPhotoCache.markKnownMissing(machine.id)
        assertTrue(LearnedPhotoCache.isKnownMissing(machine.id))
        assertNull(LocationPhotoResolver.resolveForMachine(machine))
    }
}
