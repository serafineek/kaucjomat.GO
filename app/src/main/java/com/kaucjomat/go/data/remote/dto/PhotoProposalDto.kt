package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.PhotoProposal
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AdminPhotoProposalDto(
    val id: Long,
    @SerialName("machine_id") val machineId: Long,
    @SerialName("machine_name") val machineName: String = "",
    @SerialName("machine_address") val machineAddress: String = "",
    @SerialName("current_photo_url") val currentPhotoUrl: String? = null,
    @SerialName("proposed_photo_url") val proposedPhotoUrl: String = "",
    @SerialName("submitter_name") val submitterName: String = "Użytkownik",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
) {
    fun toDomain(): PhotoProposal = PhotoProposal(
        id = id,
        machineId = machineId,
        machineName = machineName.ifBlank { "Kaucjomat #$machineId" },
        machineAddress = machineAddress,
        currentPhotoUrl = currentPhotoUrl?.takeIf { it.isNotBlank() },
        proposedPhotoUrl = proposedPhotoUrl,
        submitterName = submitterName.ifBlank { "Użytkownik" },
        status = when (status.lowercase()) {
            "approved" -> ApplicationStatus.APPROVED
            "rejected" -> ApplicationStatus.REJECTED
            else -> ApplicationStatus.PENDING
        },
        createdAtLabel = formatPhotoProposalTimestamp(createdAt),
    )
}

private fun formatPhotoProposalTimestamp(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.length >= 16) {
        return "${trimmed.substring(0, 10)} ${trimmed.substring(11, 16)}"
    }
    return trimmed.take(10).ifBlank { "Przed chwilą" }
}
