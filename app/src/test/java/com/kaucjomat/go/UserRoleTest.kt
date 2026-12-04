package com.kaucjomat.go

import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession
import org.junit.Assert.assertEquals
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
}
