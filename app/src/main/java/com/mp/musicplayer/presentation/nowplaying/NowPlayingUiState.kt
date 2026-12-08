package com.mp.musicplayer.presentation.nowplaying

import androidx.compose.runtime.Immutable
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.RepeatMode
import com.mp.musicplayer.domain.model.Track

@Immutable
data class NowPlayingUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isFavorite: Boolean = false,
    val lyrics: List<LyricLine> = emptyList(),
    val audioSpec: String? = null,
    val isFetchingLyrics: Boolean = false,
    val lyricsError: String? = null
)
