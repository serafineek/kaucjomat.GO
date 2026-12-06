package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleReviews
import com.kaucjomat.go.ui.components.formatReviewComment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleReviewsTest {
    @Test
    fun `addReview dopisuje nowa opinie na poczatku listy dla kaucjomatu`() = runBlocking {
        val before = SampleReviews.observeForMachine(11L).first().size

        SampleReviews.addReview(
            machineId = 11L,
            authorName = "Test User",
            rating = 5,
            comment = "Sprawny i szybki automat.",
        )

        val after = SampleReviews.observeForMachine(11L).first()
        assertEquals(before + 1, after.size)
        assertTrue(after.first().authorName == "Test User")
        assertEquals(5, after.first().rating)
    }

    @Test
    fun `formatReviewComment laczy wybrane tagi i opcjonalny komentarz`() {
        assertEquals(
            "Szybki zwrot • Czysto",
            formatReviewComment(setOf("Czysto", "Szybki zwrot"), "   "),
        )
        assertEquals(
            "Kolejka — duzo osob przed otwarciem",
            formatReviewComment(setOf("Kolejka"), "  duzo osob przed otwarciem "),
        )
        assertEquals(
            "Brak uwag",
            formatReviewComment(emptySet(), " Brak uwag "),
        )
    }
}
