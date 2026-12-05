package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.StoreAlert
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AlertDto(
    val id: Long,
    @SerialName("machine_id") val machineId: Long,
    val title: String,
    val message: String,
    @SerialName("is_resolved") val isResolved: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
) {
    fun toDomain(): StoreAlert = StoreAlert(
        id = id,
        machineId = machineId,
        title = title,
        message = message,
        isResolved = isResolved,
        createdAtLabel = createdAt.take(16).replace('T', ' ').ifBlank { "Przed chwilą" },
    )
}
