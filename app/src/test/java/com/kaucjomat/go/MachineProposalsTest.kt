package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.GooglePlacePhotoResolver
import com.kaucjomat.go.data.remote.KartaViewPhotoResolver
import com.kaucjomat.go.data.repository.SupabaseMachineProposalRepository
import com.kaucjomat.go.domain.model.ApplicationStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
    fun googlePlacePhotoResolverExtractsMediaUrlCleanly() {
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

        val url = GooglePlacePhotoResolver.extractPhotoMediaUrl(sampleResponse, "test-api-key")
        assertEquals(
            "https://places.googleapis.com/v1/places/ChIJ123/photos/AUjq9j/media?maxWidthPx=640&key=test-api-key",
            url,
        )
        assertNull(GooglePlacePhotoResolver.extractPhotoMediaUrl("{}", "test-api-key"))
    }

    @Test
    fun kartaViewPhotoResolverExtractsHttpsUrlCleanly() {
        val sampleResponse = """
            {
              "result": {
                "data": [
                  {
                    "fileurlLTh": "http://storage13.openstreetcam.org/files/photo/2020/7/26/lth/sample.jpg"
                  }
                ]
              }
            }
        """.trimIndent()

        assertEquals(
            "https://storage13.openstreetcam.org/files/photo/2020/7/26/lth/sample.jpg",
            KartaViewPhotoResolver.extractPhotoUrl(sampleResponse),
        )
        assertNull(KartaViewPhotoResolver.extractPhotoUrl("""{"result":{"data":[]}}"""))
    }
}
