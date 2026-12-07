package com.mp.musicplayer.presentation.browse

import com.mp.musicplayer.domain.model.Album

sealed interface BrowseUiState {
    data object Loading : BrowseUiState
    data object Empty : BrowseUiState
    data class Success(val albums: List<Album>) : BrowseUiState
}
