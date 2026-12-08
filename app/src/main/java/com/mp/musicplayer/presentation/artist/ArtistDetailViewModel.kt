package com.mp.musicplayer.presentation.artist

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.MusicRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ArtistDetailUiState {
    data object Loading : ArtistDetailUiState
    data object Empty : ArtistDetailUiState
    @Immutable
    data class Success(
        val artistName: String,
        val albumArtUri: String?,
        val tracks: List<Track>
    ) : ArtistDetailUiState
}

class ArtistDetailViewModel(
    private val artistName: String,
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ArtistDetailUiState>(ArtistDetailUiState.Loading)
    val uiState: StateFlow<ArtistDetailUiState> = _uiState.asStateFlow()

    init {
        loadArtistTracks()
    }

    private fun loadArtistTracks() {
        viewModelScope.launch {
            val tracks = musicRepository.getTracksByArtist(artistName)
            if (tracks.isEmpty()) {
                _uiState.value = ArtistDetailUiState.Empty
            } else {
                _uiState.value = ArtistDetailUiState.Success(
                    artistName = artistName,
                    albumArtUri = tracks.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = tracks
                )
            }
        }
    }
}
