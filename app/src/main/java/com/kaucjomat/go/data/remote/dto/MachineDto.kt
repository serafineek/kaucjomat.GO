package com.kaucjomat.go.data.remote.dto

import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * Reprezentacja wiersza tabeli `public.machines` (oraz wyniku RPC `get_nearest_machines`) z Supabase.
 */
@Serializable
data class MachineDto(
    val id: Long,
    val code: String,
    val name: String,
    @SerialName("store_name") val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val status: String = "working",
    @SerialName("fill_pct") val fillPct: Int = 0,
    @SerialName("rating_avg") val ratingAvg: Double = 5.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("opening_hours") val openingHours: String = "06:00-22:00",
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("distance_meters") val distanceMeters: Double? = null,
    val capacity: Int = 500,
    @SerialName("last_estimated_at") val lastEstimatedAt: String? = null,
) {
    fun toDomain(): Machine = Machine(
        id = id,
        code = code,
        name = name,
        storeName = storeName,
        address = address,
        latitude = latitude,
        longitude = longitude,
        status = MachineStatus.fromDbValue(status),
        fillPct = fillPct.coerceIn(0, 100),
        ratingAvg = ratingAvg,
        ratingCount = ratingCount,
        openingHours = openingHours,
        photoUrl = photoUrl,
        distanceMeters = distanceMeters?.roundToInt(),
        capacity = capacity.coerceAtLeast(1),
        lastEstimatedLabel = lastEstimatedAt?.take(16)?.replace('T', ' ')?.let { "Aktualizacja: $it" }
            ?: "Szacowane po ruchu",
    )
}

/**
 * Payload dodania lub aktualizacji kaucjomatu w tabeli `public.machines`.
 */
@Serializable
data class UpsertMachineRequest(
    val code: String,
    val name: String,
    @SerialName("store_name") val storeName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    @SerialName("fill_pct") val fillPct: Int,
    @SerialName("opening_hours") val openingHours: String,
    val capacity: Int,
    @SerialName("photo_url") val photoUrl: String? = null,
)
