package com.mp.musicplayer.presentation.library

import androidx.compose.runtime.Immutable
import com.mp.musicplayer.domain.model.Album
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track

enum class LibraryFilter(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

@Immutable
data class ArtistGroup(
    val name: String,
    val tracks: List<Track>,
    val albumArtUri: String?
)

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    @Immutable
    data class Empty(
        val permissionDenied: Boolean
    ) : LibraryUiState

    @Immutable
    data class Success(
        val tracks: List<Track>,
        val albums: List<Album>,
        val artists: List<ArtistGroup>,
        val playlists: List<Playlist>,
        val selectedFilter: LibraryFilter
    ) : LibraryUiState
}
