package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.StoreApplication
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Lokalny magazyn wniosków sklepów wykorzystywany w trybie demo / offline.
 */
object SampleStoreApplications {
    private val nextId = AtomicLong(10L)

    private val state = MutableStateFlow(
        listOf(
            StoreApplication(
                id = 1L,
                machineId = 11L,
                storeName = "Lidl Polska Sp. z o.o.",
                nip = "781-189-73-58",
                status = ApplicationStatus.PENDING,
                createdAtLabel = "Dzisiaj, 09:40",
            ),
            StoreApplication(
                id = 2L,
                machineId = 19L,
                storeName = "Kaufland Markety",
                nip = "899-236-72-73",
                status = ApplicationStatus.PENDING,
                createdAtLabel = "Wczoraj, 16:10",
            ),
        ),
    )

    fun observeAll(): Flow<List<StoreApplication>> = state.asStateFlow()

    fun currentAll(): List<StoreApplication> = state.value

    fun add(
        machineId: Long,
        storeName: String,
        nip: String,
    ): StoreApplication {
        val created = StoreApplication(
            id = nextId.incrementAndGet(),
            machineId = machineId,
            storeName = storeName.trim(),
            nip = nip.trim(),
            status = ApplicationStatus.PENDING,
            createdAtLabel = "Przed chwilą",
        )
        state.update { listOf(created) + it }
        return created
    }

    /**
     * Zmienia status wniosku sklepu na zaakceptowany lub odrzucony w trybie demo.
     */
    fun reviewApplication(
        applicationId: Long,
        approved: Boolean,
    ): StoreApplication? {
        val targetStatus = if (approved) ApplicationStatus.APPROVED else ApplicationStatus.REJECTED
        var updatedItem: StoreApplication? = null
        state.update { items ->
            items.map { item ->
                if (item.id == applicationId) {
                    item.copy(status = targetStatus).also { updatedItem = it }
                } else {
                    item
                }
            }
        }
        return updatedItem
    }
}
