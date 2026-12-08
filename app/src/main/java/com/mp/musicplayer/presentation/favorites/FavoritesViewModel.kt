package com.mp.musicplayer.presentation.favorites

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data object Empty : FavoritesUiState
    @Immutable
    data class Success(val tracks: List<Track>) : FavoritesUiState
}

class FavoritesViewModel(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = combine(
        musicRepository.observeTracks(),
        playlistRepository.observeFavoriteTrackIds()
    ) { tracks, favoriteIds ->
        val favoriteTracks = tracks.filter { it.id in favoriteIds }
        if (favoriteTracks.isEmpty()) {
            FavoritesUiState.Empty
        } else {
            FavoritesUiState.Success(favoriteTracks)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FavoritesUiState.Loading
        )
}
