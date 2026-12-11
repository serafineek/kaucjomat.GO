package com.kaucjomat.go.domain.repository

import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import kotlinx.coroutines.flow.StateFlow

/**
 * Kontrakt rejestracji, logowania i zarządzania sesją ról użytkowników.
 */
interface AuthRepository {
    val session: StateFlow<UserSession>

    suspend fun syncSessionFromBackend() {}

    suspend fun signIn(email: String, password: String): Result<UserSession>

    suspend fun signInWithGoogle(
        idToken: String,
        rawNonce: String? = null,
        emailHint: String? = null,
        displayNameHint: String? = null,
    ): Result<UserSession>

    suspend fun signUp(
        email: String,
        password: String,
        displayName: String,
    ): Result<UserSession>

    suspend fun resetPassword(email: String): Result<Unit> = Result.success(Unit)

    suspend fun signOut(): Result<Unit>

    suspend fun deleteAccount(): Result<Unit>

    fun switchDemoRole(role: UserRole)

    fun addReturnedItems(itemsCount: Int) {}
}
