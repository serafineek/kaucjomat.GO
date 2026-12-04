package com.kaucjomat.go.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.domain.repository.MachinePhotoRepository
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val MACHINE_PHOTOS_BUCKET = "machine-photos"
private const val MAX_IMAGE_DIMENSION_PX = 1280
private const val JPEG_QUALITY = 82

/**
 * Kompresuje zdjęcie i wysyła je do bucketu Supabase Storage `machine-photos`,
 * aktualizując kolumnę `photo_url` wybranego kaucjomatu.
 */
class SupabaseMachinePhotoRepository(
    private val context: Context,
) : MachinePhotoRepository {

    override suspend fun uploadMachinePhoto(
        machineId: Long,
        imageUri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        val client = SupabaseClientProvider.client
            ?: return@withContext Result.failure(
                IllegalStateException("Skonfiguruj SUPABASE_URL i SUPABASE_ANON_KEY, aby wysyłać zdjęcia."),
            )

        runCatching {
            val jpegBytes = compressUriToJpeg(imageUri)
            val objectPath = "machines/machine_${machineId}_${System.currentTimeMillis()}.jpg"

            val bucket = client.storage.from(MACHINE_PHOTOS_BUCKET)
            bucket.upload(objectPath, jpegBytes) {
                upsert = true
            }
            val publicUrl = bucket.publicUrl(objectPath)

            client.postgrest.from("machines").update(
                {
                    set("photo_url", publicUrl)
                },
            ) {
                filter {
                    eq("id", machineId)
                }
            }

            publicUrl
        }
    }

    private fun compressUriToJpeg(uri: Uri): ByteArray {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Nie udało się odczytać wybranego zdjęcia.")

        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: error("Nieprawidłowy format obrazu.")

        val maxDim = max(decoded.width, decoded.height)
        val scaled = if (maxDim > MAX_IMAGE_DIMENSION_PX) {
            val ratio = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
            val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        scaled.recycle()
        return out.toByteArray()
    }
}
