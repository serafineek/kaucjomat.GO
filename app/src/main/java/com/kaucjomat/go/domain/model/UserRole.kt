package com.kaucjomat.go.domain.model

/**
 * Rola użytkownika w systemie kaucjomat.go (zgodna z enum `user_role` w Supabase).
 */
enum class UserRole(
    val dbValue: String,
    val label: String,
) {
    USER("user", "Użytkownik"),
    STORE("sklep", "Sklep"),
    ADMIN("admin", "Administrator"),
    ;

    companion object {
        fun fromDbValue(value: String?): UserRole =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: USER
    }
}
