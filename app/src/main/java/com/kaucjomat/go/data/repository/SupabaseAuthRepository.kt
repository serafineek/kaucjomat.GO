package com.kaucjomat.go.data.repository

import com.kaucjomat.go.BuildConfig
import com.kaucjomat.go.data.local.AuthSessionStore
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.ProfileDto
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.domain.repository.AuthRepository
import com.kaucjomat.go.ui.util.LegalLinks
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Repozytorium autoryzacji oparte o Supabase Auth i tabelę profili `public.profiles`.
 * Tryb lokalnych kont demo jest ściśle ograniczony wyłącznie do kompilacji `BuildConfig.DEBUG`.
 */
class SupabaseAuthRepository : AuthRepository {
    private val _session = MutableStateFlow(
        if (SupabaseClientProvider.isConfigured) {
            // Przy skonfigurowanym Supabase nie ufamy bez weryfikacji roli z dysku - czekamy na syncSessionFromBackend()
            AuthSessionStore.loadSession()?.copy(role = UserRole.USER) ?: UserSession()
        } else {
            AuthSessionStore.loadSession() ?: UserSession()
        },
    )
    override val session: StateFlow<UserSession> = _session.asStateFlow()

    private fun updateAuthenticatedSession(newSession: UserSession): UserSession {
        _session.value = newSession
        if (newSession.isAuthenticated) {
            AuthSessionStore.saveSession(newSession)
        } else {
            AuthSessionStore.clearSession()
        }
        return newSession
    }

    override suspend fun syncSessionFromBackend() {
        val client = SupabaseClientProvider.client ?: return
        runCatching {
            client.auth.awaitInitialization()
            val user = client.auth.currentUserOrNull()
            if (user == null) {
                updateAuthenticatedSession(UserSession())
                return
            }
            val profile = fetchProfile(client, user.id)
            val resolvedEmail = user.email ?: _session.value.email
            val resolvedName = profile?.displayName
                ?: resolvedEmail?.substringBefore("@")
                ?: "Użytkownik"
            updateAuthenticatedSession(
                UserSession(
                    userId = user.id,
                    email = resolvedEmail,
                    displayName = resolvedName,
                    role = UserRole.fromDbValue(profile?.role),
                    isAuthenticated = true,
                    returnedCount = profile?.returnedCount ?: _session.value.returnedCount,
                ),
            )
        }
    }

    override suspend fun signIn(email: String, password: String): Result<UserSession> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("Podaj poprawny e-mail oraz hasło (min. 6 znaków)."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            if (!BuildConfig.DEBUG) {
                return Result.failure(IllegalStateException("Usługa logowania jest tymczasowo niedostępna."))
            }
            val role = inferLocalDemoRole(cleanEmail)
            val localSession = UserSession(
                userId = "local-${cleanEmail.hashCode()}",
                email = cleanEmail,
                displayName = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                role = role,
                isAuthenticated = true,
            )
            return Result.success(updateAuthenticatedSession(localSession))
        }

        return runCatching {
            client.auth.signInWith(Email) {
                this.email = cleanEmail
                this.password = password
            }
            val user = client.auth.currentUserOrNull()
                ?: error("Brak aktywnej sesji użytkownika.")
            val profile = fetchProfile(client, user.id)
            val newSession = UserSession(
                userId = user.id,
                email = user.email ?: cleanEmail,
                displayName = profile?.displayName ?: cleanEmail.substringBefore("@"),
                role = UserRole.fromDbValue(profile?.role),
                isAuthenticated = true,
                returnedCount = profile?.returnedCount ?: 0,
            )
            updateAuthenticatedSession(newSession)
        }.recoverCatching { err ->
            throw IllegalStateException(translateAuthError(err))
        }
    }

    override suspend fun signInWithGoogle(
        idToken: String,
        rawNonce: String?,
        emailHint: String?,
        displayNameHint: String?,
    ): Result<UserSession> {
        val cleanToken = idToken.trim()
        if (cleanToken.isBlank()) {
            return Result.failure(IllegalArgumentException("Brak poprawnego tokena logowania Google."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            if (!BuildConfig.DEBUG) {
                return Result.failure(IllegalStateException("Logowanie przez Google jest tymczasowo niedostępne."))
            }
            val cleanEmail = emailHint?.trim()?.takeIf { it.isNotBlank() } ?: "uzytkownik.google@kaucjomat.go"
            val cleanName = displayNameHint?.trim()?.takeIf { it.isNotBlank() }
                ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            val localSession = UserSession(
                userId = "google-local-${cleanEmail.hashCode()}",
                email = cleanEmail,
                displayName = cleanName,
                role = inferLocalDemoRole(cleanEmail),
                isAuthenticated = true,
            )
            return Result.success(updateAuthenticatedSession(localSession))
        }

        return runCatching {
            client.auth.signInWith(IDToken) {
                this.idToken = cleanToken
                provider = Google
                if (!rawNonce.isNullOrBlank()) {
                    nonce = rawNonce
                }
            }
            val user = client.auth.currentUserOrNull()
                ?: error("Brak aktywnej sesji po logowaniu przez Google.")
            val profile = fetchProfile(client, user.id)
            val resolvedEmail = user.email ?: emailHint
            val resolvedName = profile?.displayName
                ?: displayNameHint?.takeIf { it.isNotBlank() }
                ?: resolvedEmail?.substringBefore("@")
                ?: "Użytkownik Google"

            val newSession = UserSession(
                userId = user.id,
                email = resolvedEmail,
                displayName = resolvedName,
                role = UserRole.fromDbValue(profile?.role),
                isAuthenticated = true,
                returnedCount = profile?.returnedCount ?: 0,
            )
            updateAuthenticatedSession(newSession)
        }.recoverCatching { err ->
            throw IllegalStateException(translateAuthError(err))
        }
    }

    override suspend fun signUp(
        email: String,
        password: String,
        displayName: String,
    ): Result<UserSession> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        if (cleanEmail.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("Podaj poprawny e-mail oraz hasło (min. 6 znaków)."))
        }

        val client = SupabaseClientProvider.client
        if (client == null) {
            if (!BuildConfig.DEBUG) {
                return Result.failure(IllegalStateException("Rejestracja jest tymczasowo niedostępna."))
            }
            val localSession = UserSession(
                userId = "local-${cleanEmail.hashCode()}",
                email = cleanEmail,
                displayName = cleanName,
                role = UserRole.USER,
                isAuthenticated = true,
            )
            return Result.success(updateAuthenticatedSession(localSession))
        }

        return runCatching {
            client.auth.signUpWith(
                provider = Email,
                redirectUrl = LegalLinks.EMAIL_CONFIRMATION_REDIRECT_URL,
            ) {
                this.email = cleanEmail
                this.password = password
                data = buildJsonObject {
                    put("display_name", cleanName)
                }
            }
            val user = client.auth.currentUserOrNull()
            val newSession = UserSession(
                userId = user?.id,
                email = cleanEmail,
                displayName = cleanName,
                role = UserRole.USER,
                isAuthenticated = user != null,
            )
            updateAuthenticatedSession(newSession)
        }.recoverCatching { err ->
            throw IllegalStateException(translateAuthError(err))
        }
    }

    override suspend fun resetPassword(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Wpisz poprawny adres e-mail, aby wysłać link resetu hasła."))
        }
        val client = SupabaseClientProvider.client
            ?: return Result.success(Unit)
        return runCatching {
            client.auth.resetPasswordForEmail(cleanEmail)
            Unit
        }.recoverCatching { err ->
            throw IllegalStateException(translateAuthError(err))
        }
    }

    override suspend fun signOut(): Result<Unit> {
        val client = SupabaseClientProvider.client
        return try {
            // Odepnij token FCM z bazy zanim unieważnimy sesję JWT
            runCatching { AppRepositories.deviceTokenRepository.unregisterCurrentToken() }
            val remoteResult = runCatching { client?.auth?.signOut() }
            remoteResult.map { Unit }
        } finally {
            _session.value = UserSession()
            AuthSessionStore.clearSession()
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        val client = SupabaseClientProvider.client
        return runCatching {
            if (client != null) {
                runCatching { AppRepositories.deviceTokenRepository.unregisterCurrentToken() }
                client.postgrest.rpc("delete_own_account")
                runCatching { client.auth.signOut() }
            }
            _session.value = UserSession()
            AuthSessionStore.clearSession()
        }
    }

    override fun switchDemoRole(role: UserRole) {
        if (!BuildConfig.DEBUG) return
        val current = _session.value
        val fallbackName = when (role) {
            UserRole.USER -> "Demo Użytkownik"
            UserRole.STORE -> "Demo Sklep (Biedronka)"
            UserRole.ADMIN -> "Demo Administrator"
        }
        val fallbackEmail = when (role) {
            UserRole.USER -> "demo.user@kaucjomat.go"
            UserRole.STORE -> "demo.sklep@kaucjomat.go"
            UserRole.ADMIN -> "demo.admin@kaucjomat.go"
        }
        val preservedName = current.displayName.takeIf {
            current.isAuthenticated && it.isNotBlank() && !it.startsWith("Demo ")
        }
        updateAuthenticatedSession(
            UserSession(
                userId = current.userId ?: "demo-${role.dbValue}",
                email = current.email ?: fallbackEmail,
                displayName = preservedName ?: fallbackName,
                role = role,
                isAuthenticated = true,
                returnedCount = current.returnedCount,
            ),
        )
    }

    override fun addReturnedItems(itemsCount: Int) {
        if (itemsCount <= 0) return
        val current = _session.value
        if (!current.isAuthenticated) return
        updateAuthenticatedSession(
            current.copy(returnedCount = (current.returnedCount + itemsCount).coerceAtLeast(0)),
        )
    }

    private suspend fun fetchProfile(
        client: io.github.jan.supabase.SupabaseClient,
        userId: String,
    ): ProfileDto? = runCatching {
        client.postgrest.from("profiles")
            .select { filter { eq("id", userId) } }
            .decodeList<ProfileDto>()
            .firstOrNull()
    }.getOrNull()

    private fun inferLocalDemoRole(email: String): UserRole =
        when {
            email.contains("admin", ignoreCase = true) -> UserRole.ADMIN
            email.contains("sklep", ignoreCase = true) -> UserRole.STORE
            else -> UserRole.USER
        }

    private fun translateAuthError(err: Throwable): String {
        val raw = err.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            "invalid login credentials" in lower || "invalid_credentials" in lower ->
                "Nieprawidłowy adres e-mail lub hasło."
            "email not confirmed" in lower ->
                "Konto wymaga potwierdzenia - sprawdź skrzynkę e-mail (także folder Spam)."
            "user already registered" in lower || "already been registered" in lower ->
                "Konto z tym adresem e-mail już istnieje. Zaloguj się lub zresetuj hasło."
            "password should be at least" in lower || "weak_password" in lower ->
                "Hasło jest za krótkie - wpisz co najmniej 6 znaków."
            "invalid email" in lower || "unable to validate email" in lower ->
                "Podaj poprawny adres e-mail."
            "rate limit" in lower || "too many requests" in lower || "429" in lower ->
                "Zbyt wiele prób w krótkim czasie. Odczekaj chwilę i spróbuj ponownie."
            "unable to resolve host" in lower || "failed to connect" in lower || "timeout" in lower ->
                "Brak połączenia z serwerem. Sprawdź dostęp do internetu."
            raw.isNotBlank() -> raw
            else -> "Wystąpił błąd autoryzacji. Spróbuj ponownie."
        }
    }
}
