package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.MachineProposal
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MachineProposalDto(
    val id: Long,
    @SerialName("store_name") val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("opening_hours") val openingHours: String = "06:00-22:00",
    val note: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
) {
    fun toDomain(): MachineProposal = MachineProposal(
        id = id,
        storeName = storeName,
        address = address,
        latitude = latitude,
        longitude = longitude,
        openingHours = openingHours,
        note = note,
        photoUrl = photoUrl,
        status = ApplicationStatus.fromDbValue(status),
        createdAtLabel = createdAt.take(10).ifBlank { "Przed chwilą" },
    )
}

@Serializable
data class NewMachineProposalRequest(
    @SerialName("user_id") val userId: String?,
    @SerialName("store_name") val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("opening_hours") val openingHours: String,
    val note: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
)
