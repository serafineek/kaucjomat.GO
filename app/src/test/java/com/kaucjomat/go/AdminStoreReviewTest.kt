package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleStoreApplications
import com.kaucjomat.go.data.repository.SupabaseStoreApplicationRepository
import com.kaucjomat.go.domain.model.ApplicationStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminStoreReviewTest {

    @Test
    fun approveApplicationUpdatesStatusToApproved() = runBlocking {
        val created = SampleStoreApplications.add(
            machineId = 4L,
            storeName = "Testowy Sklep Akceptacja",
            nip = "1234567890",
        )
        val repository = SupabaseStoreApplicationRepository()

        val result = repository.reviewApplication(applicationId = created.id, approved = true)

        assertTrue(result.isSuccess)
        assertEquals(ApplicationStatus.APPROVED, result.getOrNull()?.status)
        val observed = repository.observeAllApplications().first().firstOrNull { it.id == created.id }
        assertNotNull(observed)
        assertEquals(ApplicationStatus.APPROVED, observed?.status)
    }

    @Test
    fun rejectApplicationUpdatesStatusToRejected() = runBlocking {
        val created = SampleStoreApplications.add(
            machineId = 7L,
            storeName = "Testowy Sklep Odrzucenie",
            nip = "0987654321",
        )
        val repository = SupabaseStoreApplicationRepository()

        val result = repository.reviewApplication(applicationId = created.id, approved = false)

        assertTrue(result.isSuccess)
        assertEquals(ApplicationStatus.REJECTED, result.getOrNull()?.status)
    }

    @Test
    fun reviewUnknownApplicationReturnsFailure() = runBlocking {
        val repository = SupabaseStoreApplicationRepository()

        val result = repository.reviewApplication(applicationId = 999_999L, approved = true)

        assertTrue(result.isFailure)
    }
}
