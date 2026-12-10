package com.kaucjomat.go.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.DeviceTokenUpsertRequest
import com.kaucjomat.go.domain.repository.DeviceTokenRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Zapisuje token FCM zalogowanego użytkownika przez bezpieczne RPC `register_device_token`
 * (obsługa współdzielonego urządzenia bez konfliktu RLS + zachowanie preferencji `push_enabled`).
 */
class SupabaseDeviceTokenRepository : DeviceTokenRepository {

    private val cachedToken = AtomicReference<String?>(null)

    override suspend fun registerToken(
        token: String,
        pushEnabled: Boolean?,
    ): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return Result.failure(IllegalArgumentException("Token FCM nie może być pusty."))
        }
        cachedToken.set(cleanToken)

        val client = SupabaseClientProvider.client ?: return Result.success(Unit)
        runCatching { client.auth.awaitInitialization() }
        val userId = client.auth.currentUserOrNull()?.id ?: return Result.success(Unit)

        return runCatching {
            val rpcParams = buildJsonObject {
                put("p_fcm_token", cleanToken)
                if (pushEnabled != null) {
                    put("p_push_enabled", pushEnabled)
                }
            }
            val rpcResult = runCatching {
                client.postgrest.rpc("register_device_token", rpcParams)
            }
            if (rpcResult.isFailure) {
                // Fallback przed wdrożeniem migracji 0013
                client.postgrest.from("device_tokens").upsert(
                    DeviceTokenUpsertRequest(
                        userId = userId,
                        fcmToken = cleanToken,
                        pushEnabled = pushEnabled ?: true,
                        updatedAt = Instant.now().toString(),
                    ),
                ) {
                    onConflict = "fcm_token"
                }
            }
        }
    }

    override suspend fun syncCurrentFirebaseToken(
        context: Context,
        pushEnabled: Boolean?,
    ): Result<String?> {
        val appContext = context.applicationContext
        val firebaseReady = ensureFirebaseInitialized(appContext)
        if (!firebaseReady) {
            return Result.success(cachedToken.get())
        }

        val token = fetchFirebaseToken() ?: return Result.success(cachedToken.get())
        registerToken(token, pushEnabled).onFailure { err ->
            return Result.failure(err)
        }
        return Result.success(token)
    }

    override suspend fun unregisterCurrentToken(): Result<Unit> {
        val token = cachedToken.getAndSet(null) ?: return Result.success(Unit)
        val client = SupabaseClientProvider.client ?: return Result.success(Unit)
        val userId = client.auth.currentUserOrNull()?.id ?: return Result.success(Unit)
        return runCatching {
            val rpcResult = runCatching {
                client.postgrest.rpc(
                    "unregister_device_token",
                    buildJsonObject { put("p_fcm_token", token) },
                )
            }
            if (rpcResult.isFailure) {
                client.postgrest.from("device_tokens").delete {
                    filter {
                        eq("user_id", userId)
                        eq("fcm_token", token)
                    }
                }
            }
        }
    }

    override fun lastRegisteredToken(): String? = cachedToken.get()

    private fun ensureFirebaseInitialized(context: Context): Boolean {
        if (FirebaseApp.getApps(context).isNotEmpty()) return true
        val options = runCatching { FirebaseOptions.fromResource(context) }.getOrNull() ?: return false
        return runCatching {
            FirebaseApp.initializeApp(context, options)
            true
        }.getOrDefault(false)
    }

    private suspend fun fetchFirebaseToken(): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (cont.isActive) {
                    cont.resume(if (task.isSuccessful) task.result else null)
                }
            }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }
}
