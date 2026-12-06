package com.kaucjomat.go.data.remote

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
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
 * Obsługuje wybór konta Google w systemowym Credential Manager (z bezpiecznym fallbackiem
 * w trybie testów lokalnych przed konfiguracją kluczy OAuth/Supabase).
 */
object GoogleSignInHelper {

    val isConfigured: Boolean
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun requestGoogleIdToken(context: Context): Result<GoogleSignInPayload> {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            if (!SupabaseClientProvider.isConfigured) {
                return Result.success(
                    GoogleSignInPayload(
                        idToken = "local-google-demo",
                        email = "uzytkownik.google@kaucjomat.go",
                        displayName = "Konto Google (Test)",
                    ),
                )
            }
            return Result.failure(
                IllegalStateException("Skonfiguruj GOOGLE_WEB_CLIENT_ID w local.properties, aby logować przez Google."),
            )
        }

        val rawNonce = UUID.randomUUID().toString()
        val hashedNonce = sha256Hex(rawNonce)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .setNonce(hashedNonce)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(
                context = context,
                request = request,
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(
                    GoogleSignInPayload(
                        idToken = googleCredential.idToken,
                        rawNonce = rawNonce,
                        email = googleCredential.id,
                        displayName = googleCredential.displayName,
                    ),
                )
            } else {
                Result.failure(IllegalStateException("Nieobsługiwany typ poświadczeń Google."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Anulowano logowanie przez Google."))
        } catch (_: NoCredentialException) {
            Result.failure(
                IllegalStateException(
                    "Brak dostępnego konta Google na telefonie lub nieprawidłowy GOOGLE_WEB_CLIENT_ID / SHA-1.",
                ),
            )
        } catch (err: GetCredentialException) {
            Result.failure(IllegalStateException(err.message ?: "Błąd logowania przez Google."))
        }
    }

    internal fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
