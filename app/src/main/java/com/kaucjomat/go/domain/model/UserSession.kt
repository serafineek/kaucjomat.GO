package com.kaucjomat.go.domain.model

/**
 * Aktualna sesja użytkownika wraz z jego rolą i dorobkiem oddanych opakowań.
 */
data class UserSession(
    val userId: String? = null,
    val email: String? = null,
    val displayName: String = "Gość",
    val role: UserRole = UserRole.USER,
    val isAuthenticated: Boolean = false,
    val returnedCount: Int = 0,
) {
    val initials: String
        get() = displayName
            .split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "KG" }

    val estimatedDepositPln: Double
        get() = returnedCount.coerceAtLeast(0) * 0.50

    val ecoRankTitle: String
        get() = when {
            returnedCount >= 500 -> "Legenda Recyklingu"
            returnedCount >= 150 -> "Mistrz Kaucji"
            returnedCount >= 50 -> "Eko Bohater"
            returnedCount >= 10 -> "Eko Poszukiwacz"
            else -> "Eko Start"
        }

    val ecoNextRankTarget: Int?
        get() = when {
            returnedCount >= 500 -> null
            returnedCount >= 150 -> 500
            returnedCount >= 50 -> 150
            returnedCount >= 10 -> 50
            else -> 10
        }

    val ecoRankProgress: Float
        get() {
            val count = returnedCount.coerceAtLeast(0)
            return when {
                count >= 500 -> 1f
                count >= 150 -> (count - 150) / 350f
                count >= 50 -> (count - 50) / 100f
                count >= 10 -> (count - 10) / 40f
                else -> count / 10f
            }.coerceIn(0f, 1f)
        }
}
