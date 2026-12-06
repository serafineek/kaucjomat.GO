package com.kaucjomat.go

import com.kaucjomat.go.data.local.AuthSessionStore
import com.kaucjomat.go.data.remote.GoogleSignInHelper
import com.kaucjomat.go.data.repository.SupabaseAuthRepository
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserRoleTest {
    @Test
    fun `fromDbValue mapuje poprawnie role user sklep admin`() {
        assertEquals(UserRole.USER, UserRole.fromDbValue("user"))
        assertEquals(UserRole.STORE, UserRole.fromDbValue("sklep"))
        assertEquals(UserRole.ADMIN, UserRole.fromDbValue("admin"))
        assertEquals(UserRole.USER, UserRole.fromDbValue(null))
    }

    @Test
    fun `initials tworzy inicjaly z nazwy uzytkownika`() {
        val session = UserSession(displayName = "Anna Kowalska")
        assertEquals("AK", session.initials)
    }

    @Test
    fun `signInWithGoogle loguje uzytkownika lokalnie i odrzuca pusty token`() = runBlocking {
        val repo = SupabaseAuthRepository()
        val invalid = repo.signInWithGoogle(idToken = "   ")
        assertTrue(invalid.isFailure)

        val valid = repo.signInWithGoogle(
            idToken = "test-id-token",
            emailHint = "jan.nowak@gmail.com",
            displayNameHint = "Jan Nowak",
        )
        assertTrue(valid.isSuccess)
        val session = valid.getOrThrow()
        assertTrue(session.isAuthenticated)
        assertEquals("Jan Nowak", session.displayName)
        assertEquals("jan.nowak@gmail.com", session.email)
        assertEquals(64, GoogleSignInHelper.sha256Hex("nonce").length)
    }

    @Test
    fun `AuthSessionStore bez inicjalizacji bezpiecznie zwraca null`() {
        assertEquals(null, AuthSessionStore.loadSession())
    }
}
