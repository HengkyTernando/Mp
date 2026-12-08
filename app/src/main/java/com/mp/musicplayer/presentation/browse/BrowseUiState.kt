package com.mp.musicplayer.presentation.browse

import androidx.compose.runtime.Immutable
import com.mp.musicplayer.domain.model.Album

sealed interface BrowseUiState {
    data object Loading : BrowseUiState
    data object Empty : BrowseUiState
    @Immutable
    data class Success(val albums: List<Album>) : BrowseUiState
}
