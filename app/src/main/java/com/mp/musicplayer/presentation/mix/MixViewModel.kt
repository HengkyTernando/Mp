package com.mp.musicplayer.presentation.mix

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MixUiState {
    data object Loading : MixUiState
    @Immutable
    data class Success(val playlists: List<Playlist>) : MixUiState
}

class MixViewModel(
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    val uiState: StateFlow<MixUiState> = playlistRepository.observePlaylists()
        .map { playlists -> MixUiState.Success(playlists) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = MixUiState.Loading
        )

    fun createMixAlbum(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            playlistRepository.createPlaylist(name.trim())
        }
    }

    fun deleteMixAlbum(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }
}
