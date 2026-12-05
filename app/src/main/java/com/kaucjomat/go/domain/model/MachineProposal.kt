package com.kaucjomat.go.domain.model

/**
 * Zgłoszenie nowego (brakującego) kaucjomatu przez użytkownika, wymagające akceptacji administratora.
 */
data class MachineProposal(
    val id: Long,
    val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val openingHours: String,
    val note: String?,
    val photoUrl: String? = null,
    val status: ApplicationStatus,
    val createdAtLabel: String,
)
