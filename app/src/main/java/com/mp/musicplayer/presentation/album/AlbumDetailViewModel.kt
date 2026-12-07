package com.mp.musicplayer.presentation.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.repository.MusicRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlbumDetailViewModel(
    private val albumId: Long,
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AlbumDetailUiState>(AlbumDetailUiState.Loading)
    val uiState: StateFlow<AlbumDetailUiState> = _uiState.asStateFlow()

    init {
        loadAlbumTracks()
    }

    private fun loadAlbumTracks() {
        viewModelScope.launch {
            val tracks = musicRepository.getTracksByAlbum(albumId)
            if (tracks.isEmpty()) {
                _uiState.value = AlbumDetailUiState.Empty
            } else {
                val first = tracks.first()
                _uiState.value = AlbumDetailUiState.Success(
                    albumTitle = first.album,
                    artistName = first.artist,
                    albumArtUri = tracks.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = tracks
                )
            }
        }
    }
}
