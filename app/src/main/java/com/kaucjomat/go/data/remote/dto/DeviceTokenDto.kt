package com.kaucjomat.go.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Payload zapisu lub aktualizacji tokena FCM w tabeli `public.device_tokens`.
 */
@Serializable
data class DeviceTokenUpsertRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("fcm_token") val fcmToken: String,
    @SerialName("push_enabled") val pushEnabled: Boolean = true,
    @SerialName("updated_at") val updatedAt: String,
)
