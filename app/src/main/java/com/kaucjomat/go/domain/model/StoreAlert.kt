package com.kaucjomat.go.domain.model

/**
 * Alert operacyjny dla sklepu dotyczący przepełnienia, awarii lub opróżnienia kaucjomatu.
 */
data class StoreAlert(
    val id: Long,
    val machineId: Long,
    val title: String,
    val message: String,
    val isResolved: Boolean,
    val createdAtLabel: String,
)
