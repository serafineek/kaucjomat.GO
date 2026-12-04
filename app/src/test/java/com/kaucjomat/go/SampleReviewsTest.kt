package com.kaucjomat.go

import com.kaucjomat.go.data.local.SampleReviews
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
}
