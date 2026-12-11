package com.kaucjomat.go.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String = "Użytkownik",
    val role: String = "user",
    @SerialName("returned_count") val returnedCount: Int = 0,
)
