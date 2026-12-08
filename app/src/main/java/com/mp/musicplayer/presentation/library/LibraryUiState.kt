package com.mp.musicplayer.presentation.library

import com.mp.musicplayer.domain.model.Album
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track

enum class LibraryFilter(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

data class ArtistGroup(
    val name: String,
    val tracks: List<Track>,
    val albumArtUri: String?
)

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Empty(
        val permissionDenied: Boolean
    ) : LibraryUiState

    data class Success(
        val tracks: List<Track>,
        val albums: List<Album>,
        val artists: List<ArtistGroup>,
        val playlists: List<Playlist>,
        val selectedFilter: LibraryFilter
    ) : LibraryUiState
}
