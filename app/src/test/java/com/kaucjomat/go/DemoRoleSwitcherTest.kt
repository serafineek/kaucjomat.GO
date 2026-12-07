package com.kaucjomat.go

import com.kaucjomat.go.data.repository.SupabaseAuthRepository
import com.kaucjomat.go.domain.model.UserRole
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoRoleSwitcherTest {

    @Test
    fun switchDemoRoleUpdatesSessionRoleAndAuthenticationState() = runBlocking {
        val repository = SupabaseAuthRepository()
        assertFalse(repository.session.value.isAuthenticated)
        assertEquals(UserRole.USER, repository.session.value.role)

        repository.switchDemoRole(UserRole.STORE)
        assertTrue(repository.session.value.isAuthenticated)
        assertEquals(UserRole.STORE, repository.session.value.role)

        repository.switchDemoRole(UserRole.ADMIN)
        assertTrue(repository.session.value.isAuthenticated)
        assertEquals(UserRole.ADMIN, repository.session.value.role)

        repository.signOut()
        assertFalse(repository.session.value.isAuthenticated)
        assertEquals(UserRole.USER, repository.session.value.role)

        repository.switchDemoRole(UserRole.STORE)
        assertTrue(repository.session.value.isAuthenticated)
        val deleted = repository.deleteAccount()
        assertTrue(deleted.isSuccess)
        assertFalse(repository.session.value.isAuthenticated)
        assertEquals(UserRole.USER, repository.session.value.role)
    }
}
