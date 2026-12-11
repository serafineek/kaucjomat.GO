package com.kaucjomat.go.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.remote.dto.MachineDto
import com.kaucjomat.go.domain.repository.MachinePhotoRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private const val MACHINE_PHOTOS_BUCKET = "machine-photos"
private const val MAX_IMAGE_DIMENSION_PX = 1280
private const val JPEG_QUALITY = 82
private const val MAX_UPLOAD_BYTES = 2 * 1024 * 1024 // 2 MB zgodnie z limitem bucketu

/**
 * Bezpiecznie kompresuje zdjęcie (dwuetapowe skalowanie `inSampleSize` bez OOM + korekcja obrotu EXIF)
 * i wysyła je do bucketu Supabase Storage `machine-photos`.
 */
class SupabaseMachinePhotoRepository(
    context: Context,
) : MachinePhotoRepository {

    private val appContext = context.applicationContext

    override suspend fun uploadMachinePhoto(
        machineId: Long,
        imageUri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        val client = SupabaseClientProvider.client
            ?: return@withContext Result.failure(
                IllegalStateException("Skonfiguruj SUPABASE_URL i SUPABASE_ANON_KEY, aby wysyłać zdjęcia."),
            )
        if (client.auth.currentUserOrNull() == null) {
            return@withContext Result.failure(
                IllegalStateException("Zaloguj się, aby wysłać zdjęcie kaucjomatu."),
            )
        }

        runCatching {
            val jpegBytes = compressUriToJpeg(imageUri)
            // Ścieżka machines/<machineId>/... zgodna z utwardzoną polityką Storage dla roli 'sklep' i 'admin'
            val objectPath = "machines/$machineId/photo_${System.currentTimeMillis()}.jpg"

            val bucket = client.storage.from(MACHINE_PHOTOS_BUCKET)
            bucket.upload(objectPath, jpegBytes) {
                upsert = false
                contentType = ContentType.Image.JPEG
            }
            val publicUrl = bucket.publicUrl(objectPath)

            val updatedRows = runCatching {
                client.postgrest.from("machines").update(
                    {
                        set("photo_url", publicUrl)
                    },
                ) {
                    filter { eq("id", machineId) }
                    select()
                }.decodeList<MachineDto>()
            }.getOrElse { err ->
                runCatching { bucket.delete(objectPath) }
                throw err
            }

            if (updatedRows.isEmpty()) {
                runCatching { bucket.delete(objectPath) }
                error("Brak uprawnień do aktualizacji zdjęcia tego kaucjomatu.")
            }

            LearnedPhotoCache.saveRemotePhotoUrl(machineId, publicUrl)
            AppRepositories.machineRepository.invalidateCache()
            publicUrl
        }
    }

    override suspend fun submitPhotoProposalForMachine(
        machineId: Long,
        imageUri: Uri,
    ): Result<Long> = withContext(Dispatchers.IO) {
        val client = SupabaseClientProvider.client
            ?: return@withContext AppRepositories.photoProposalRepository.submitPhotoProposal(
                machineId = machineId,
                photoUrl = imageUri.toString(),
            )
        val userId = client.auth.currentUserOrNull()?.id
            ?: return@withContext Result.failure(
                IllegalStateException("Zaloguj się, aby zaproponować zdjęcie kaucjomatu."),
            )

        runCatching {
            val jpegBytes = compressUriToJpeg(imageUri)
            val objectPath = "photo-proposals/${userId}_${machineId}_${System.currentTimeMillis()}.jpg"
            val bucket = client.storage.from(MACHINE_PHOTOS_BUCKET)
            bucket.upload(objectPath, jpegBytes) {
                upsert = false
                contentType = ContentType.Image.JPEG
            }
            val publicUrl = bucket.publicUrl(objectPath)

            AppRepositories.photoProposalRepository
                .submitPhotoProposal(machineId = machineId, photoUrl = publicUrl)
                .getOrElse { err ->
                    runCatching { bucket.delete(objectPath) }
                    throw err
                }
        }
    }

    override suspend fun uploadProposalPhoto(imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val client = SupabaseClientProvider.client
            ?: return@withContext Result.failure(
                IllegalStateException("Skonfiguruj SUPABASE_URL i SUPABASE_ANON_KEY, aby wysyłać zdjęcia."),
            )
        val userId = client.auth.currentUserOrNull()?.id
            ?: return@withContext Result.failure(
                IllegalStateException("Zaloguj się, aby załączyć zdjęcie do zgłoszenia."),
            )

        runCatching {
            val jpegBytes = compressUriToJpeg(imageUri)
            val objectPath = "proposals/${userId}_${System.currentTimeMillis()}.jpg"
            val bucket = client.storage.from(MACHINE_PHOTOS_BUCKET)
            bucket.upload(objectPath, jpegBytes) {
                upsert = false
                contentType = ContentType.Image.JPEG
            }
            bucket.publicUrl(objectPath)
        }
    }

    private fun compressUriToJpeg(uri: Uri): ByteArray {
        val resolver = appContext.contentResolver

        // 1. Odczyt samych wymiarów bez alokacji pełnej bitmapy (ochrona przed OOM na aparatach 50-200 MP)
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOptions) }
            ?: error("Nie udało się odczytać wybranego zdjęcia.")

        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            error("Nieprawidłowy format obrazu.")
        }

        // 2. Odczyt orientacji EXIF (np. zdjęcia pionowe z aparatu)
        val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
            runCatching {
                when (
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
        } ?: 0f

        var sampleSize = 1
        while (max(boundsOptions.outWidth / sampleSize, boundsOptions.outHeight / sampleSize) > MAX_IMAGE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: error("Nie udało się zdekodować wybranego obrazu.")

        var oriented: Bitmap? = null
        var scaled: Bitmap? = null
        try {
            oriented = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } else {
                decoded
            }

            val maxDim = max(oriented.width, oriented.height)
            scaled = if (maxDim > MAX_IMAGE_DIMENSION_PX) {
                val ratio = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
                val targetW = (oriented.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (oriented.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
            } else {
                oriented
            }

            var quality = JPEG_QUALITY
            val out = ByteArrayOutputStream()
            while (quality >= 50) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (out.size() <= MAX_UPLOAD_BYTES) break
                quality -= 10
            }
            val bytes = out.toByteArray()
            if (bytes.isEmpty() || bytes.size > MAX_UPLOAD_BYTES) {
                error("Zdjęcie jest zbyt duże (maks. 2 MB).")
            }
            return bytes
        } finally {
            if (scaled != null && scaled !== oriented && scaled !== decoded) scaled.recycle()
            if (oriented != null && oriented !== decoded) oriented.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }
}
