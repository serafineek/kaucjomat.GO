package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.ApplicationStatus
import com.kaucjomat.go.domain.model.StoreApplication
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StoreApplicationDto(
    val id: Long,
    @SerialName("machine_id") val machineId: Long,
    @SerialName("store_name") val storeName: String,
    val nip: String,
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
) {
    fun toDomain(): StoreApplication = StoreApplication(
        id = id,
        machineId = machineId,
        storeName = storeName,
        nip = nip,
        status = ApplicationStatus.fromDbValue(status),
        createdAtLabel = createdAt.take(10).ifBlank { "Przed chwilą" },
    )
}

@Serializable
data class NewStoreApplicationRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("machine_id") val machineId: Long,
    @SerialName("store_name") val storeName: String,
    val nip: String,
)
