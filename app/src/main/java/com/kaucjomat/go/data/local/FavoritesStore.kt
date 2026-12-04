package com.kaucjomat.go.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "kaucjomat_favorites"
private const val KEY_FAVORITE_IDS = "favorite_machine_ids"

/**
 * Lokalny magazyn ulubionych kaucjomatów oparty o SharedPreferences i StateFlow.
 */
class FavoritesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _favoriteIds = MutableStateFlow(loadFavoriteIds())
    val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    fun toggleFavorite(machineId: Long): Boolean {
        val updated = _favoriteIds.value.toMutableSet()
        val added = if (updated.contains(machineId)) {
            updated.remove(machineId)
            false
        } else {
            updated.add(machineId)
            true
        }
        _favoriteIds.value = updated
        prefs.edit().putStringSet(KEY_FAVORITE_IDS, updated.map { it.toString() }.toSet()).apply()
        return added
    }

    private fun loadFavoriteIds(): Set<Long> {
        val raw = prefs.getStringSet(KEY_FAVORITE_IDS, null) ?: return setOf(4L)
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }
}
