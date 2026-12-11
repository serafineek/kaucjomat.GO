package com.kaucjomat.go.domain.model

import com.kaucjomat.go.domain.repository.UgcTargetType

enum class ContentReportStatus(val dbValue: String, val label: String) {
    PENDING("pending", "Oczekuje"),
    REVIEWED("reviewed", "Usunięto treść"),
    DISMISSED("dismissed", "Odrzucono");

    companion object {
        fun fromDbValue(raw: String?): ContentReportStatus =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

enum class ModerationAction(val dbValue: String) {
    REMOVE_CONTENT("remove_content"),
    DISMISS("dismiss"),
}

/**
 * Zgłoszenie nieodpowiedniej treści użytkownika (opinii lub zdjęcia) widoczne w Panelu Administratora.
 */
data class ContentReport(
    val id: Long,
    val targetType: UgcTargetType,
    val machineId: Long,
    val machineName: String,
    val machineAddress: String,
    val machinePhotoUrl: String? = null,
    val reviewId: Long? = null,
    val reviewAuthor: String? = null,
    val reviewRating: Int? = null,
    val reviewComment: String? = null,
    val reporterName: String = "Użytkownik",
    val reason: String,
    val details: String? = null,
    val status: ContentReportStatus = ContentReportStatus.PENDING,
    val createdAtLabel: String = "Przed chwilą",
)
