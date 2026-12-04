package com.kaucjomat.go.domain.model

/**
 * Model domenowy pojedynczego kaucjomatu (wspólny pasek zapełnienia oraz zdjęcie podglądowe).
 */
data class Machine(
    val id: Long,
    val code: String,
    val name: String,
    val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val status: MachineStatus,
    val fillPct: Int,
    val ratingAvg: Double,
    val ratingCount: Int,
    val openingHours: String,
    val photoUrl: String? = null,
    val distanceMeters: Int? = null,
    val capacity: Int = 500,
    val lastEstimatedLabel: String = "Szacowane po ruchu",
)
