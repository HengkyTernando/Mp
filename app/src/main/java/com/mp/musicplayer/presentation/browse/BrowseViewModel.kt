package com.mp.musicplayer.presentation.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Album
import com.mp.musicplayer.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class BrowseViewModel(
    musicRepository: MusicRepository
) : ViewModel() {

    val uiState: StateFlow<BrowseUiState> = musicRepository.observeTracks()
        .map { tracks ->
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

            if (albums.isEmpty()) {
                BrowseUiState.Empty
            } else {
                BrowseUiState.Success(albums)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BrowseUiState.Loading
        )
}
