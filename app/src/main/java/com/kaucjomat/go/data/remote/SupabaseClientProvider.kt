package com.kaucjomat.go.data.remote

import android.os.Build
import com.kaucjomat.go.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

/**
 * Dostarcza wspólną instancję klienta Supabase, jeśli skonfigurowano klucze w local.properties.
 * Jawnie wymusza silnik OkHttp z pingInterval dla stabilnego połączenia WebSocket (Realtime).
 * W lokalnych testach JVM (`Build.FINGERPRINT == null`) zachowuje tryb offline/demo dla determinizmu testów.
 */
object SupabaseClientProvider {
    private val isLocalUnitTestJvm: Boolean
        get() = runCatching { Build.FINGERPRINT == null }.getOrDefault(false)

    val isConfigured: Boolean
        get() = !isLocalUnitTestJvm &&
            BuildConfig.SUPABASE_URL.trim().startsWith("https://") &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    val client: SupabaseClient? by lazy {
        if (!isConfigured) {
            null
        } else {
            createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
            ) {
                httpEngine = OkHttp.create {
                    config {
                        pingInterval(20, TimeUnit.SECONDS)
                        retryOnConnectionFailure(true)
                    }
                }
                install(Postgrest)
                install(Auth)
                install(Storage)
                install(Realtime) {
                    reconnectDelay = 15.seconds
                }
            }
        }
    }
}
