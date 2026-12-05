package com.kaucjomat.go.domain.repository

import android.content.Context

/**
 * Kontrakt rejestracji tokenów FCM urządzenia oraz synchronizacji preferencji powiadomień.
 */
interface DeviceTokenRepository {
    suspend fun registerToken(token: String, pushEnabled: Boolean = true): Result<Unit>

    suspend fun syncCurrentFirebaseToken(context: Context, pushEnabled: Boolean = true): Result<String?>

    fun lastRegisteredToken(): String?
}
