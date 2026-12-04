package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.MachineReview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Lokalne opinie startowe spójne z makietą i seedem bazy danych.
 */
object SampleReviews {
    private val nextId = AtomicLong(100L)

    private val state = MutableStateFlow(
        listOf(
            MachineReview(
                id = 1L,
                machineId = 4L,
                authorName = "Michał K.",
                rating = 5,
                comment = "Szybko przyjmuje opakowania kaucyjne, brak kolejki i czytelny paragon.",
                createdAtLabel = "Dzisiaj, 09:15",
            ),
            MachineReview(
                id = 2L,
                machineId = 4L,
                authorName = "Anna Nowak",
                rating = 5,
                comment = "Automat czysty i sprawny, obsługa sklepu szybko opróżnia kosz.",
                createdAtLabel = "Wczoraj, 18:30",
            ),
            MachineReview(
                id = 3L,
                machineId = 11L,
                authorName = "Tomasz W.",
                rating = 4,
                comment = "Sprawny, ale wieczorem bywa prawie pełny.",
                createdAtLabel = "2 dni temu",
            ),
            MachineReview(
                id = 4L,
                machineId = 7L,
                authorName = "Kamil Z.",
                rating = 4,
                comment = "Dobra lokalizacja w galerii, czasem wymaga restartu po zapełnieniu.",
                createdAtLabel = "3 dni temu",
            ),
            MachineReview(
                id = 5L,
                machineId = 19L,
                authorName = "Karolina M.",
                rating = 5,
                comment = "Duży automat, bardzo szybko liczy butelki i puszki.",
                createdAtLabel = "Tydzień temu",
            ),
        ),
    )

    fun observeForMachine(machineId: Long): Flow<List<MachineReview>> =
        state.map { reviews -> reviews.filter { it.machineId == machineId } }

    fun addReview(
        machineId: Long,
        authorName: String,
        rating: Int,
        comment: String,
    ) {
        val review = MachineReview(
            id = nextId.incrementAndGet(),
            machineId = machineId,
            authorName = authorName,
            rating = rating.coerceIn(1, 5),
            comment = comment.trim(),
            createdAtLabel = "Przed chwilą",
        )
        state.update { listOf(review) + it }
    }
}
