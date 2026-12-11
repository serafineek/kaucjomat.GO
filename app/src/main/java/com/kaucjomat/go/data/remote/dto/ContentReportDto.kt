package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.ContentReport
import com.kaucjomat.go.domain.model.ContentReportStatus
import com.kaucjomat.go.domain.repository.UgcTargetType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AdminContentReportDto(
    val id: Long,
    @SerialName("target_type") val targetType: String = "review",
    @SerialName("machine_id") val machineId: Long,
    @SerialName("machine_name") val machineName: String = "",
    @SerialName("machine_address") val machineAddress: String = "",
    @SerialName("machine_photo_url") val machinePhotoUrl: String? = null,
    @SerialName("review_id") val reviewId: Long? = null,
    @SerialName("review_author") val reviewAuthor: String? = null,
    @SerialName("review_rating") val reviewRating: Int? = null,
    @SerialName("review_comment") val reviewComment: String? = null,
    @SerialName("reporter_name") val reporterName: String = "Użytkownik",
    val reason: String = "Treść nieodpowiednia",
    val details: String? = null,
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
) {
    fun toDomain(): ContentReport = ContentReport(
        id = id,
        targetType = if (targetType.equals("photo", ignoreCase = true)) {
            UgcTargetType.PHOTO
        } else {
            UgcTargetType.REVIEW
        },
        machineId = machineId,
        machineName = machineName.ifBlank { "Kaucjomat #$machineId" },
        machineAddress = machineAddress,
        machinePhotoUrl = machinePhotoUrl?.takeIf { it.isNotBlank() },
        reviewId = reviewId,
        reviewAuthor = reviewAuthor?.takeIf { it.isNotBlank() },
        reviewRating = reviewRating,
        reviewComment = reviewComment?.takeIf { it.isNotBlank() },
        reporterName = reporterName.ifBlank { "Użytkownik" },
        reason = reason,
        details = details?.takeIf { it.isNotBlank() },
        status = ContentReportStatus.fromDbValue(status),
        createdAtLabel = formatTimestampLabel(createdAt),
    )
}

private fun formatTimestampLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.length >= 16) {
        return "${trimmed.substring(0, 10)} ${trimmed.substring(11, 16)}"
    }
    return trimmed.take(10).ifBlank { "Przed chwilą" }
}
