package com.kaucjomat.go.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kaucjomat.go.BuildConfig
import java.security.MessageDigest
import java.util.UUID

/**
 * Wynik pobrania poświadczeń konta Google przez Android Credential Manager.
 */
data class GoogleSignInPayload(
    val idToken: String,
    val rawNonce: String? = null,
    val email: String? = null,
    val displayName: String? = null,
)

/**
 * Obsługuje wybór konta Google w systemowym Credential Manager.
 * Dla jawnego kliknięcia przycisku używa zalecanego przez Google `GetSignInWithGoogleOption`
 * (odpornego na 24h cooldown One-Tap oraz wyłączone „Prośby o zalogowanie” w ustawieniach telefonu),
 * z bezpiecznym fallbackiem do `GetGoogleIdOption`.
 */
object GoogleSignInHelper {

    val isConfigured: Boolean
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun requestGoogleIdToken(context: Context): Result<GoogleSignInPayload> {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            if (BuildConfig.DEBUG && !SupabaseClientProvider.isConfigured) {
                return Result.success(
                    GoogleSignInPayload(
                        idToken = "local-google-demo",
                        email = "uzytkownik.google@kaucjomat.go",
                        displayName = "Konto Google (Test)",
                    ),
                )
            }
            return Result.failure(
                IllegalStateException("Logowanie przez Google nie jest obecnie skonfigurowane."),
            )
        }

        val activityContext = findActivity(context) ?: context
        val credentialManager = CredentialManager.create(activityContext)
        val rawNonce = UUID.randomUUID().toString()
        val hashedNonce = sha256Hex(rawNonce)

        // 1. Główna ścieżka pod przycisk „Kontynuuj przez Google”: GetSignInWithGoogleOption
        val buttonOption = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(hashedNonce)
            .build()
        val buttonRequest = GetCredentialRequest.Builder()
            .addCredentialOption(buttonOption)
            .build()

        val firstAttempt = try {
            Result.success(
                credentialManager.getCredential(
                    context = activityContext,
                    request = buttonRequest,
                ),
            )
        } catch (cancelled: GetCredentialCancellationException) {
            return Result.failure(IllegalStateException("Anulowano logowanie przez Google.", cancelled))
        } catch (err: GetCredentialException) {
            Result.failure(err)
        }

        val response = firstAttempt.getOrElse { primaryErr ->
            // 2. Zapasowa ścieżka: GetGoogleIdOption (na wypadek starszych wersji Google Play Services)
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .setNonce(hashedNonce)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackOption)
                .build()

            try {
                credentialManager.getCredential(
                    context = activityContext,
                    request = fallbackRequest,
                )
            } catch (cancelled: GetCredentialCancellationException) {
                return Result.failure(IllegalStateException("Anulowano logowanie przez Google.", cancelled))
            } catch (_: NoCredentialException) {
                return Result.failure(
                    IllegalStateException(
                        "Brak dostępnego konta Google na telefonie lub nieprawidłowy GOOGLE_WEB_CLIENT_ID / SHA-1.",
                    ),
                )
            } catch (fallbackErr: GetCredentialException) {
                val msg = fallbackErr.message?.takeIf { it.isNotBlank() }
                    ?: primaryErr.message?.takeIf { it.isNotBlank() }
                    ?: "Błąd logowania przez Google."
                return Result.failure(IllegalStateException(msg))
            }
        }

        return extractGooglePayload(response, rawNonce)
    }

    private fun extractGooglePayload(
        result: GetCredentialResponse,
        rawNonce: String,
    ): Result<GoogleSignInPayload> {
        val credential = result.credential
        return if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            runCatching {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInPayload(
                    idToken = googleCredential.idToken,
                    rawNonce = rawNonce,
                    email = googleCredential.id,
                    displayName = googleCredential.displayName,
                )
            }.recoverCatching {
                throw IllegalStateException("Nie udało się odczytać tokena konta Google.")
            }
        } else {
            Result.failure(IllegalStateException("Nieobsługiwany typ poświadczeń Google."))
        }
    }

    private tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    internal fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
