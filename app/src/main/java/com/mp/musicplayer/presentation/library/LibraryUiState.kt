package com.mp.musicplayer.presentation.library

import com.mp.musicplayer.domain.model.Track

enum class LibraryFilter(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Empty(
        val permissionDenied: Boolean
    ) : LibraryUiState

    data class Success(
        val tracks: List<Track>,
        val selectedFilter: LibraryFilter
    ) : LibraryUiState
}
