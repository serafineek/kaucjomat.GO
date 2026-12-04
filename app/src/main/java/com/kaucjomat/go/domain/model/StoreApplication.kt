package com.kaucjomat.go.domain.model

/**
 * Status rozpatrzenia wniosku sklepu o dostęp do statystyk kaucjomatu.
 */
enum class ApplicationStatus(
    val dbValue: String,
    val label: String,
) {
    PENDING("pending", "Oczekuje na akceptację admina"),
    APPROVED("approved", "Zaakceptowany"),
    REJECTED("rejected", "Odrzucony"),
    ;

    companion object {
        fun fromDbValue(value: String?): ApplicationStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

/**
 * Wniosek sklepu o dostęp do statystyk oraz alertów wybranego automatu.
 */
data class StoreApplication(
    val id: Long,
    val machineId: Long,
    val storeName: String,
    val nip: String,
    val status: ApplicationStatus,
    val createdAtLabel: String,
)
