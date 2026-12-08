package com.mp.musicplayer.presentation.mix

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MixDetailUiState {
    data object Loading : MixDetailUiState
    @Immutable
    data class Success(
        val playlist: Playlist,
        val mixTracks: List<Track>,
        val allAvailableTracks: List<Track>
    ) : MixDetailUiState
}

class MixDetailViewModel(
    private val playlistId: Long,
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository
) : ViewModel() {

    val uiState: StateFlow<MixDetailUiState> = combine(
        playlistRepository.observePlaylistById(playlistId),
        musicRepository.observeTracks()
    ) { playlist, allTracks ->
        if (playlist == null) {
            MixDetailUiState.Loading
        } else {
            val trackMap = allTracks.associateBy { it.id }
            val mixTracks = playlist.trackIds.mapNotNull { trackMap[it] }

            MixDetailUiState.Success(
                playlist = playlist,
                mixTracks = mixTracks,
                allAvailableTracks = allTracks
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = MixDetailUiState.Loading
        )

    fun addTrackToMix(trackId: Long) {
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun removeTrackFromMix(trackId: Long) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun deleteMix(onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                playlistRepository.deletePlaylist(playlistId)
                onDeleted()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep user on screen if deletion fails
            }
        }
    }
}
