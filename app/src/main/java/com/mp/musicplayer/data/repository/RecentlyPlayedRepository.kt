package com.mp.musicplayer.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists and exposes the user's recently played track IDs.
 */
class RecentlyPlayedRepository(context: Context) {
    private val prefs = context.getSharedPreferences("recently_played_prefs", Context.MODE_PRIVATE)
    private val _recentlyPlayedIds = MutableStateFlow<List<Long>>(loadFromPrefs())
    val recentlyPlayedIds: StateFlow<List<Long>> = _recentlyPlayedIds.asStateFlow()

    fun addRecentlyPlayed(trackId: Long) {
        val current = _recentlyPlayedIds.value.toMutableList()
        current.remove(trackId)
        current.add(0, trackId)
        val updated = current.take(20)
        _recentlyPlayedIds.value = updated
        saveToPrefs(updated)
    }

    private fun loadFromPrefs(): List<Long> {
        val raw = prefs.getString("track_ids", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.toLongOrNull() }
    }

    private fun saveToPrefs(ids: List<Long>) {
        prefs.edit().putString("track_ids", ids.joinToString(",")).apply()
    }
}
