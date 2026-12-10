package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.MachineReview
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReviewDto(
    val id: Long,
    @SerialName("machine_id") val machineId: Long,
    @SerialName("author_name") val authorName: String,
    val rating: Int,
    val comment: String,
    @SerialName("created_at") val createdAt: String = "",
) {
    fun toDomain(): MachineReview = MachineReview(
        id = id,
        machineId = machineId,
        authorName = authorName,
        rating = rating.coerceIn(1, 5),
        comment = comment,
        createdAtLabel = createdAt.take(10).ifBlank { "Przed chwilą" },
    )
}

@Serializable
data class NewReviewRequest(
    @SerialName("machine_id") val machineId: Long,
    @SerialName("user_id") val userId: String,
    @SerialName("author_name") val authorName: String,
    val rating: Int,
    val comment: String,
)
