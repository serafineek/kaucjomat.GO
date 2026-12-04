package com.kaucjomat.go.domain.repository

import android.net.Uri

/**
 * Kontrakt przesyłania zdjęć kaucjomatów do chmury.
 */
interface MachinePhotoRepository {
    suspend fun uploadMachinePhoto(machineId: Long, imageUri: Uri): Result<String>
}
