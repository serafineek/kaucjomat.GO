package com.kaucjomat.go.domain.model

/**
 * Aktualna sesja użytkownika wraz z jego rolą w aplikacji.
 */
data class UserSession(
    val userId: String? = null,
    val email: String? = null,
    val displayName: String = "Gość",
    val role: UserRole = UserRole.USER,
    val isAuthenticated: Boolean = false,
) {
    val initials: String
        get() = displayName
            .split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "KG" }
}
