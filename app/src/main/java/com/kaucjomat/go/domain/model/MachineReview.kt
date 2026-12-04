package com.kaucjomat.go.domain.model

/**
 * Opinia użytkownika (ocena gwiazdkowa i komentarz) dla kaucjomatu.
 */
data class MachineReview(
    val id: Long,
    val machineId: Long,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val createdAtLabel: String,
)
