package com.kaucjomat.go.data.local

import android.content.Context
import android.content.SharedPreferences
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.domain.model.UserSession

private const val PREFS_NAME = "kaucjomat_auth_session"
private const val KEY_AUTHENTICATED = "is_authenticated"
private const val KEY_USER_ID = "user_id"
private const val KEY_EMAIL = "email"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_ROLE = "role"
private const val KEY_RETURNED_COUNT = "returned_count"

/**
 * Lekki magazyn lokalnej sesji użytkownika w SharedPreferences (bezpieczny no-op w testach JVM).
 */
object AuthSessionStore {
    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun loadSession(): UserSession? {
        val store = prefs ?: return null
        if (!store.getBoolean(KEY_AUTHENTICATED, false)) return null
        return UserSession(
            userId = store.getString(KEY_USER_ID, null),
            email = store.getString(KEY_EMAIL, null),
            displayName = store.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() } ?: "Użytkownik",
            role = UserRole.fromDbValue(store.getString(KEY_ROLE, null)),
            isAuthenticated = true,
            returnedCount = store.getInt(KEY_RETURNED_COUNT, 0).coerceAtLeast(0),
        )
    }

    fun saveSession(session: UserSession) {
        val store = prefs ?: return
        if (!session.isAuthenticated) {
            clearSession()
            return
        }
        store.edit()
            .putBoolean(KEY_AUTHENTICATED, true)
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_DISPLAY_NAME, session.displayName)
            .putString(KEY_ROLE, session.role.dbValue)
            .putInt(KEY_RETURNED_COUNT, session.returnedCount.coerceAtLeast(0))
            .apply()
    }

    fun clearSession() {
        prefs?.edit()?.clear()?.apply()
    }
}
