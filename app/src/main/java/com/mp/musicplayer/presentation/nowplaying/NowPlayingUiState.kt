package com.mp.musicplayer.presentation.nowplaying

import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.RepeatMode
import com.mp.musicplayer.domain.model.Track

data class NowPlayingUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isFavorite: Boolean = false,
    val lyrics: List<LyricLine> = emptyList(),
    val activeLyricIndex: Int = -1,
    val audioSpec: String? = null,
    val isFetchingLyrics: Boolean = false,
    val lyricsError: String? = null
) {
    val progress: Float
        get() = if (durationMs > 0L) {
            (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
