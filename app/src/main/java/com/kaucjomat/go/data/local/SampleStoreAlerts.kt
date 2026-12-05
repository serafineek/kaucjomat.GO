package com.kaucjomat.go.data.local

import com.kaucjomat.go.domain.model.StoreAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Lokalny magazyn alertów sklepu oraz przełącznika powiadomień PUSH w trybie demo / offline.
 */
object SampleStoreAlerts {
    private val nextId = AtomicLong(100L)
    private val pushEnabled = MutableStateFlow(true)

    private val alertsState = MutableStateFlow(
        listOf(
            StoreAlert(
                id = 1L,
                machineId = 4L,
                title = "Kosz opróżniony przez obsługę (0%)",
                message = "Automat gotowy do przyjmowania opakowań.",
                isResolved = true,
                createdAtLabel = "Dzisiaj, 08:15",
            ),
            StoreAlert(
                id = 2L,
                machineId = 11L,
                title = "Zbliża się przepełnienie (86%)",
                message = "Szacowane zapełnienie przekroczyło 80% pojemności kosza.",
                isResolved = false,
                createdAtLabel = "Dzisiaj, 11:40",
            ),
            StoreAlert(
                id = 3L,
                machineId = 19L,
                title = "Kaucjomat pełny – wymagana obsługa",
                message = "Użytkownik zgłosił przepełnienie automatu (100%).",
                isResolved = false,
                createdAtLabel = "Dzisiaj, 12:05",
            ),
        ),
    )

    fun observeAlerts(machineId: Long): Flow<List<StoreAlert>> =
        alertsState.map { list -> list.filter { it.machineId == machineId } }

    fun currentAlerts(machineId: Long): List<StoreAlert> =
        alertsState.value.filter { it.machineId == machineId }

    fun observePushEnabled(): Flow<Boolean> = pushEnabled.asStateFlow()

    fun setPushEnabled(enabled: Boolean) {
        pushEnabled.value = enabled
    }

    fun addAlert(
        machineId: Long,
        title: String,
        message: String,
        isResolved: Boolean = false,
    ): StoreAlert {
        val alert = StoreAlert(
            id = nextId.incrementAndGet(),
            machineId = machineId,
            title = title,
            message = message,
            isResolved = isResolved,
            createdAtLabel = "Przed chwilą",
        )
        alertsState.update { listOf(alert) + it }
        return alert
    }

    fun resolveAlert(alertId: Long): Boolean {
        var found = false
        alertsState.update { list ->
            list.map { alert ->
                if (alert.id == alertId) {
                    found = true
                    alert.copy(isResolved = true)
                } else {
                    alert
                }
            }
        }
        return found
    }

    fun resolveAllForMachine(machineId: Long) {
        alertsState.update { list ->
            list.map { alert ->
                if (alert.machineId == machineId && !alert.isResolved) {
                    alert.copy(isResolved = true)
                } else {
                    alert
                }
            }
        }
    }
}
