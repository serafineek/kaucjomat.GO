package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleStoreApplications
import com.kaucjomat.go.domain.model.ApplicationStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class StoreApplicationTest {
    @Test
    fun `add zapisuje nowy wniosek sklepu ze statusem PENDING`() = runBlocking {
        val before = SampleStoreApplications.observeAll().first().size

        val created = SampleStoreApplications.add(
            machineId = 4L,
            storeName = "Społem #12",
            nip = "813-345-67-89",
        )

        val after = SampleStoreApplications.observeAll().first()
        assertEquals(before + 1, after.size)
        assertEquals(ApplicationStatus.PENDING, created.status)
        assertEquals("Społem #12", after.first().storeName)
    }
}
