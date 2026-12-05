package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.MachineProposal
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.repository.MachineUpsertInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Lokalny magazyn zgłoszeń nowych kaucjomatów w trybie demo / offline.
 */
object SampleMachineProposals {
    private val nextId = AtomicLong(10L)

    private val state = MutableStateFlow(
        listOf(
            MachineProposal(
                id = 1L,
                storeName = "Carrefour Express",
                address = "ul. 3 Maja 11, Rzeszów",
                latitude = 50.0389,
                longitude = 22.0029,
                openingHours = "07:00-21:00",
                note = "Nowy automat ustawiony przy wejściu od ul. 3 Maja.",
                status = ApplicationStatus.PENDING,
                createdAtLabel = "Dzisiaj, 13:15",
            ),
        ),
    )

    fun observeAll(): Flow<List<MachineProposal>> = state.asStateFlow()

    fun currentAll(): List<MachineProposal> = state.value

    fun add(
        storeName: String,
        address: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        note: String?,
        photoUrl: String? = null,
    ): MachineProposal {
        val created = MachineProposal(
            id = nextId.incrementAndGet(),
            storeName = storeName.trim(),
            address = address.trim(),
            latitude = latitude,
            longitude = longitude,
            openingHours = openingHours.trim().ifBlank { "06:00-22:00" },
            note = note?.trim()?.takeIf { it.isNotBlank() },
            photoUrl = photoUrl?.trim()?.takeIf { it.isNotBlank() },
            status = ApplicationStatus.PENDING,
            createdAtLabel = "Przed chwilą",
        )
        state.update { listOf(created) + it }
        return created
    }

    fun review(proposalId: Long, approved: Boolean): MachineProposal? {
        var updatedItem: MachineProposal? = null
        val targetStatus = if (approved) ApplicationStatus.APPROVED else ApplicationStatus.REJECTED
        state.update { items ->
            items.map { item ->
                if (item.id == proposalId) {
                    item.copy(status = targetStatus).also { updatedItem = it }
                } else {
                    item
                }
            }
        }
        val proposal = updatedItem
        if (approved && proposal != null) {
            val nextNum = (SampleMachines.withDistancesFrom(null).maxOfOrNull { it.id } ?: 70L) + 1L
            val code = "#$nextNum"
            SampleMachines.upsertMachine(
                MachineUpsertInput(
                    code = code,
                    name = "Kaucjomat $code • ${proposal.storeName.substringBefore(",")}",
                    storeName = proposal.storeName,
                    address = proposal.address,
                    latitude = proposal.latitude,
                    longitude = proposal.longitude,
                    status = MachineStatus.WORKING,
                    fillPct = 0,
                    openingHours = proposal.openingHours,
                    photoUrl = proposal.photoUrl,
                ),
            )
        }
        return updatedItem
    }
}
