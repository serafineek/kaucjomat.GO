package com.kaucjomat.go.ui.navigation

/**
 * Zarządza historią odwiedzonych zakładek dolnego paska (bez duplikatów, maks. 3 pozycje),
 * dzięki czemu przycisk Cofnij wraca do poprzednio otwartej zakładki zamiast od razu zamykać aplikację.
 */
class TabHistoryStack(initialTab: Int = 0) {
    private val stack = ArrayDeque<Int>().apply { addLast(initialTab) }

    val current: Int
        get() = stack.last()

    val canGoBack: Boolean
        get() = stack.size > 1

    val snapshot: List<Int>
        get() = stack.toList()

    fun visit(tabIndex: Int) {
        if (stack.lastOrNull() == tabIndex) return
        stack.remove(tabIndex)
        stack.addLast(tabIndex)
    }

    fun popBack(): Int? {
        if (stack.size <= 1) return null
        stack.removeLast()
        return stack.last()
    }
}

/**
 * Wymaga dwukrotnego naciśnięcia przycisku Cofnij w określonym oknie czasu (domyślnie 2 s),
 * aby zapobiec przypadkowemu zamknięciu aplikacji z głównego ekranu.
 */
class DoubleBackExitGuard(
    private val windowMs: Long = 2_000L,
) {
    private var lastPressMs: Long = Long.MIN_VALUE

    /**
     * Zwraca `true`, jeśli to drugie naciśnięcie w oknie czasu i aplikacja powinna się zamknąć.
     */
    fun onBackPressed(nowMs: Long): Boolean {
        val withinWindow = lastPressMs != Long.MIN_VALUE && (nowMs - lastPressMs) in 0L..windowMs
        return if (withinWindow) {
            lastPressMs = Long.MIN_VALUE
            true
        } else {
            lastPressMs = nowMs
            false
        }
    }

    fun reset() {
        lastPressMs = Long.MIN_VALUE
    }
}
