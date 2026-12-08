package com.mp.musicplayer.presentation.album

import androidx.compose.runtime.Immutable
import com.mp.musicplayer.domain.model.Track

sealed interface AlbumDetailUiState {
    data object Loading : AlbumDetailUiState
    data object Empty : AlbumDetailUiState
    @Immutable
    data class Success(
        val albumTitle: String,
        val artistName: String,
        val albumArtUri: String?,
        val tracks: List<Track>
    ) : AlbumDetailUiState
}
