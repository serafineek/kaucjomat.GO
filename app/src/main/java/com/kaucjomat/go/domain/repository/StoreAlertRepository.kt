package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.StoreAlert
import kotlinx.coroutines.flow.Flow

/**
 * Kontrakt obsługi historii alertów sklepu oraz ustawienia powiadomień PUSH.
 */
interface StoreAlertRepository {
    fun observeAlerts(machineId: Long): Flow<List<StoreAlert>>

    suspend fun resolveAlert(alertId: Long): Result<Unit>

    fun observePushEnabled(): Flow<Boolean>

    suspend fun setPushEnabled(enabled: Boolean): Result<Unit>
}
