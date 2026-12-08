package com.mp.musicplayer.data.repository

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Persists and exposes the user's recently played track IDs without blocking the Main thread
 * on initial SharedPreferences disk reads.
 */
class RecentlyPlayedRepository(
    context: Context,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val prefs by lazy {
        appContext.getSharedPreferences("recently_played_prefs", Context.MODE_PRIVATE)
    }

    private val _recentlyPlayedIds = MutableStateFlow<List<Long>>(emptyList())
    val recentlyPlayedIds: StateFlow<List<Long>> = _recentlyPlayedIds.asStateFlow()

    init {
        scope.launch {
            _recentlyPlayedIds.value = loadFromPrefs()
        }
    }

    fun addRecentlyPlayed(trackId: Long) {
        val current = _recentlyPlayedIds.value.toMutableList()
        current.remove(trackId)
        current.add(0, trackId)
        val updated = current.take(20)
        _recentlyPlayedIds.value = updated
        scope.launch {
            saveToPrefs(updated)
        }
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
