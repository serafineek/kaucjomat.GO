package com.kaucjomat.go.data.local

import android.content.Context
import android.net.Uri
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private const val PREFS_NAME = "learned_machine_photos"
private const val KEY_PREFIX_LOCAL = "local_"
private const val KEY_PREFIX_REMOTE = "remote_"
private const val LEARNED_DIR = "learned_photos"
private const val MACHINE_PHOTOS_BUCKET = "machine-photos"

/**
 * Trwała pamięć „nauczonych” zdjęć kaucjomatów (plik JPG na telefonie + opcjonalna synchronizacja do Supabase),
 * dzięki której raz pobrane zdjęcie z Google Maps nie zużywa ponownie limitu API przy kolejnych uruchomieniach.
 */
object LearnedPhotoCache {

    @Volatile
    private var appContext: Context? = null
    private val syncedIds = ConcurrentHashMap.newKeySet<Long>()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun getLearnedPhotoUri(machineId: Long): String? {
        val ctx = appContext ?: return null
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remote = prefs.getString("$KEY_PREFIX_REMOTE$machineId", null)
        val file = photoFile(ctx, machineId)
        if (file.exists() && file.length() > 0L) {
            return Uri.fromFile(file).toString()
        }
        return remote?.takeIf { it.isNotBlank() }
    }

    suspend fun saveLearnedPhoto(machineId: Long, jpegBytes: ByteArray): String? = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext null
        if (jpegBytes.isEmpty()) return@withContext null

        val file = photoFile(ctx, machineId)
        runCatching {
            file.parentFile?.mkdirs()
            file.writeBytes(jpegBytes)
            val fileUri = Uri.fromFile(file).toString()
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("$KEY_PREFIX_LOCAL$machineId", fileUri)
                .apply()
            fileUri
        }.getOrNull()
    }

    suspend fun syncLearnedPhotoToSupabase(machineId: Long, jpegBytes: ByteArray) {
        if (jpegBytes.isEmpty() || !syncedIds.add(machineId)) return
        val client = SupabaseClientProvider.client ?: return
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getString("$KEY_PREFIX_REMOTE$machineId", null).isNullOrBlank()) return

        withContext(Dispatchers.IO) {
            runCatching {
                val hasUser = runCatching { client.auth.currentUserOrNull() != null }.getOrDefault(false)
                if (!hasUser) return@runCatching

                val objectPath = "learned/machine_$machineId.jpg"
                val bucket = client.storage.from(MACHINE_PHOTOS_BUCKET)
                bucket.upload(objectPath, jpegBytes) {
                    upsert = true
                }
                val publicUrl = bucket.publicUrl(objectPath)

                val params = buildJsonObject {
                    put("p_machine_id", machineId)
                    put("p_photo_url", publicUrl)
                }
                client.postgrest.rpc("save_learned_machine_photo", params)

                prefs.edit().putString("$KEY_PREFIX_REMOTE$machineId", publicUrl).apply()
            }
        }
    }

    private fun photoFile(context: Context, machineId: Long): File =
        File(File(context.filesDir, LEARNED_DIR), "machine_$machineId.jpg")
}
