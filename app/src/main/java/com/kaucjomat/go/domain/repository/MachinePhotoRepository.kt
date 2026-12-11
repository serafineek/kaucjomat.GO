package com.kaucjomat.go.domain.repository

import android.net.Uri

/**
 * Kontrakt przesyłania zdjęć kaucjomatów oraz zgłoszeń do chmury.
 */
interface MachinePhotoRepository {
    suspend fun uploadMachinePhoto(machineId: Long, imageUri: Uri): Result<String>

    suspend fun submitPhotoProposalForMachine(machineId: Long, imageUri: Uri): Result<Long> =
        Result.failure(UnsupportedOperationException("Proponowanie zdjęć wymaga konfiguracji Storage."))

    suspend fun uploadProposalPhoto(imageUri: Uri): Result<String> =
        Result.failure(UnsupportedOperationException("Wysyłanie zdjęć zgłoszeń wymaga konfiguracji Storage."))
}
