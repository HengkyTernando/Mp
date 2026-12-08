package com.mp.musicplayer.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Album
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(LibraryFilter.SONGS)
    private val hasPermission = MutableStateFlow(false)
    private val refreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<LibraryUiState> = combine(
        hasPermission,
        refreshTrigger
    ) { granted, _ -> granted }
        .flatMapLatest { granted ->
            if (!granted) {
                flowOf(LibraryUiState.Empty(permissionDenied = true))
            } else {
                combine(
                    musicRepository.observeTracks(),
                    playlistRepository.observePlaylists(),
                    selectedFilter
                ) { tracks, playlists, filter ->
                    if (tracks.isEmpty()) {
                        LibraryUiState.Empty(permissionDenied = false)
                    } else {
                        val albums = tracks
                            .groupBy { it.albumId }
                            .map { (albumId, albumTracks) ->
                                val first = albumTracks.first()
                                Album(
                                    id = albumId,
                                    title = first.album,
                                    artist = first.artist,
                                    albumArtUri = albumTracks.firstNotNullOfOrNull { it.albumArtUri },
                                    trackCount = albumTracks.size
                                )
                            }
                            .sortedBy { it.title.lowercase() }

                        val artists = tracks
                            .groupBy { it.artist }
                            .map { (artistName, artistTracks) ->
                                ArtistGroup(
                                    name = artistName,
                                    tracks = artistTracks,
                                    albumArtUri = artistTracks.firstNotNullOfOrNull { it.albumArtUri }
                                )
                            }
                            .sortedBy { it.name.lowercase() }

                        LibraryUiState.Success(
                            tracks = tracks,
                            albums = albums,
                            artists = artists,
                            playlists = playlists,
                            selectedFilter = filter
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = LibraryUiState.Loading
        )

    fun onPermissionResult(granted: Boolean) {
        hasPermission.value = granted
        if (granted) {
            refreshTrigger.value += 1
        }
    }

    fun selectFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlistId, trackId)
        }
    }
}
