package com.kaucjomat.go.domain.repository

import android.content.Context

/**
 * Kontrakt rejestracji tokenów FCM urządzenia oraz synchronizacji preferencji powiadomień.
 */
interface DeviceTokenRepository {
    suspend fun registerToken(token: String, pushEnabled: Boolean? = null): Result<Unit>

    suspend fun syncCurrentFirebaseToken(context: Context, pushEnabled: Boolean? = null): Result<String?>

    suspend fun unregisterCurrentToken(): Result<Unit> = Result.success(Unit)

    fun lastRegisteredToken(): String?
}
