package com.kaucjomat.go

import com.kaucjomat.go.data.remote.dto.DeviceTokenUpsertRequest
import com.kaucjomat.go.data.repository.SupabaseDeviceTokenRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTokenTest {

    @Test
    fun registerTokenCachesValidTokenAndRejectsBlankToken() = runBlocking {
        val repository = SupabaseDeviceTokenRepository()
        assertNull(repository.lastRegisteredToken())

        val invalidResult = repository.registerToken("   ")
        assertTrue(invalidResult.isFailure)

        val validResult = repository.registerToken("  sample-fcm-token-123  ", pushEnabled = true)
        assertTrue(validResult.isSuccess)
        assertEquals("sample-fcm-token-123", repository.lastRegisteredToken())
    }

    @Test
    fun upsertRequestCarriesExpectedFields() {
        val req = DeviceTokenUpsertRequest(
            userId = "user-uuid",
            fcmToken = "fcm-abc",
            pushEnabled = false,
            updatedAt = "2026-12-05T16:40:00Z",
        )
        assertEquals("user-uuid", req.userId)
        assertEquals("fcm-abc", req.fcmToken)
        assertEquals(false, req.pushEnabled)
    }
}
