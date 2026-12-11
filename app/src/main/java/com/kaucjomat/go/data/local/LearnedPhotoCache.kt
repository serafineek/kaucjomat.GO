package com.kaucjomat.go.data.local

import android.content.Context
import android.net.Uri
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private const val PREFS_NAME = "learned_machine_photos"
private const val KEY_PREFIX_LOCAL = "local_"
private const val KEY_PREFIX_REMOTE = "remote_"
private const val KEY_PREFIX_MISSING_AT = "mapillary_missing_at_v2_"
private const val MISSING_CACHE_TTL_MS = 2L * 24L * 60L * 60L * 1000L
private const val LEARNED_DIR = "learned_photos"
private const val MACHINE_PHOTOS_BUCKET = "machine-photos"

/**
 * Trwała pamięć „nauczonych” zdjęć kaucjomatów (plik JPG w cacheDir + opcjonalna synchronizacja do Supabase).
 */
object LearnedPhotoCache {

    @Volatile
    private var appContext: Context? = null
    private val syncedIds = ConcurrentHashMap.newKeySet<Long>()
    private val inMemoryMissingUntil = ConcurrentHashMap<Long, Long>()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun isKnownMissing(machineId: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        val memUntil = inMemoryMissingUntil[machineId]
        if (memUntil != null) {
            if (nowMs < memUntil) return true
            inMemoryMissingUntil.remove(machineId)
        }
        val ctx = appContext ?: return false
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val markedAt = prefs.getLong("$KEY_PREFIX_MISSING_AT$machineId", 0L)
        if (markedAt <= 0L) return false
        val valid = (nowMs - markedAt) < MISSING_CACHE_TTL_MS
        if (valid) {
            inMemoryMissingUntil[machineId] = markedAt + MISSING_CACHE_TTL_MS
        }
        return valid
    }

    fun markKnownMissing(machineId: Long, nowMs: Long = System.currentTimeMillis()) {
        inMemoryMissingUntil[machineId] = nowMs + MISSING_CACHE_TTL_MS
        val ctx = appContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("$KEY_PREFIX_MISSING_AT$machineId", nowMs)
            .apply()
    }

    fun getLearnedPhotoUri(machineId: Long): String? {
        val ctx = appContext ?: return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remote = prefs.getString("$KEY_PREFIX_REMOTE$machineId", null)
            ?.takeIf { it.startsWith("https://") && !it.contains("key=") }
        val file = photoFile(ctx, machineId)
        if (file.exists() && file.length() > 0L) {
            return Uri.fromFile(file).toString()
        }
        return remote
    }

    fun saveRemotePhotoUrl(machineId: Long, remoteUrl: String) {
        if (!remoteUrl.startsWith("https://") || remoteUrl.contains("key=")) return
        inMemoryMissingUntil.remove(machineId)
        syncedIds.add(machineId)
        val ctx = appContext ?: return
        runCatching {
            val file = photoFile(ctx, machineId)
            if (file.exists()) file.delete()
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_PREFIX_REMOTE$machineId", remoteUrl)
            .remove("$KEY_PREFIX_LOCAL$machineId")
            .remove("$KEY_PREFIX_MISSING_AT$machineId")
            .apply()
    }

    fun clearForMachine(machineId: Long) {
        inMemoryMissingUntil.remove(machineId)
        syncedIds.remove(machineId)
        val ctx = appContext ?: return
        runCatching {
            val file = photoFile(ctx, machineId)
            if (file.exists()) file.delete()
        }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_PREFIX_LOCAL$machineId")
            .remove("$KEY_PREFIX_REMOTE$machineId")
            .remove("$KEY_PREFIX_MISSING_AT$machineId")
            .apply()
    }

    suspend fun saveLearnedPhoto(machineId: Long, jpegBytes: ByteArray): String? = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext null
        if (jpegBytes.isEmpty()) return@withContext null

        val file = photoFile(ctx, machineId)
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            file.parentFile?.mkdirs()
            // Atomowy zapis przez plik tymczasowy (brak częściowo zapisanych JPEG-ów dla czytelników)
            tmpFile.writeBytes(jpegBytes)
            if (file.exists()) file.delete()
            if (!tmpFile.renameTo(file)) {
                file.writeBytes(jpegBytes)
                tmpFile.delete()
            }
            val fileUri = Uri.fromFile(file).toString()
            inMemoryMissingUntil.remove(machineId)
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("$KEY_PREFIX_LOCAL$machineId", fileUri)
                .remove("$KEY_PREFIX_MISSING_AT$machineId")
                .apply()
            fileUri
        }.getOrNull()
    }

    suspend fun syncLearnedPhotoToSupabase(machineId: Long, jpegBytes: ByteArray) {
        if (jpegBytes.isEmpty()) return
        val client = SupabaseClientProvider.client ?: return
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getString("$KEY_PREFIX_REMOTE$machineId", null).isNullOrBlank()) return

        val hasUser = runCatching { client.auth.currentUserOrNull() != null }.getOrDefault(false)
        if (!hasUser) return
        if (!syncedIds.add(machineId)) return

        var succeeded = false
        withContext(Dispatchers.IO) {
            runCatching {
                val objectPath = "learned/machine_$machineId.jpg"
                val bucket = client.storage.from(MACHINE_PHOTOS_BUCKET)
                // Write-once zgodnie z utwardzoną polityką RLS (migracja 0013)
                runCatching {
                    bucket.upload(objectPath, jpegBytes) {
                        upsert = false
                        contentType = ContentType.Image.JPEG
                    }
                }
                val publicUrl = bucket.publicUrl(objectPath)

                val params = buildJsonObject {
                    put("p_machine_id", machineId)
                    put("p_photo_url", publicUrl)
                }
                client.postgrest.rpc("save_learned_machine_photo", params)

                prefs.edit().putString("$KEY_PREFIX_REMOTE$machineId", publicUrl).apply()
                succeeded = true
            }
        }
        if (!succeeded) {
            syncedIds.remove(machineId)
        }
    }

    private fun photoFile(context: Context, machineId: Long): File =
        File(File(context.cacheDir, LEARNED_DIR), "machine_$machineId.jpg")
}
