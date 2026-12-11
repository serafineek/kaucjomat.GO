package com.kaucjomat.go.domain.model

/**
 * Propozycja zdjęcia istniejącego kaucjomatu przesłana przez użytkownika do akceptacji administratora.
 */
data class PhotoProposal(
    val id: Long,
    val machineId: Long,
    val machineName: String,
    val machineAddress: String,
    val currentPhotoUrl: String? = null,
    val proposedPhotoUrl: String,
    val submitterName: String = "Użytkownik",
    val status: ApplicationStatus = ApplicationStatus.PENDING,
    val createdAtLabel: String = "Przed chwilą",
)
