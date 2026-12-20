package com.kaucjomat.go

import com.kaucjomat.go.ui.navigation.DoubleBackExitGuard
import com.kaucjomat.go.ui.navigation.TabHistoryStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TabHistoryStackTest {

    @Test
    fun `cofanie wraca do ostatnio odwiedzonych zakladek bez duplikatow`() {
        val history = TabHistoryStack(initialTab = 0)
        assertFalse(history.canGoBack)
        assertNull(history.popBack())

        history.visit(1)
        history.visit(2)
        assertEquals(listOf(0, 1, 2), history.snapshot)
        assertTrue(history.canGoBack)

        assertEquals(1, history.popBack())
        assertEquals(0, history.popBack())
        assertFalse(history.canGoBack)
        assertNull(history.popBack())
    }

    @Test
    fun `powrot na wczesniejsza zakladke przenosi ja na szczyt stosu bez zapetlania`() {
        val history = TabHistoryStack(initialTab = 0)
        history.visit(1)
        history.visit(0)
        history.visit(1)
        history.visit(0)

        // Maksymalnie 2 unikalne wpisy zamiast 5
        assertEquals(listOf(1, 0), history.snapshot)
        assertEquals(1, history.popBack())
        assertNull(history.popBack())
    }

    @Test
    fun `DoubleBackExitGuard wymaga dwoch klikniec w ciagu 2 sekund`() {
        val guard = DoubleBackExitGuard(windowMs = 2_000L)

        assertFalse(guard.onBackPressed(nowMs = 1_000L))
        assertFalse(guard.onBackPressed(nowMs = 3_500L)) // > 2s od pierwszego
        assertTrue(guard.onBackPressed(nowMs = 4_800L))  // 1.3s od drugiego -> wyjście
        assertFalse(guard.onBackPressed(nowMs = 5_000L)) // po wyjściu resetuje stan
    }
}
