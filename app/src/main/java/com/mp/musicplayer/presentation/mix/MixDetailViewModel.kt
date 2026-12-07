package com.mp.musicplayer.presentation.mix

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MixDetailUiState {
    data object Loading : MixDetailUiState
    data class Success(
        val playlist: Playlist,
        val mixTracks: List<Track>,
        val allAvailableTracks: List<Track>
    ) : MixDetailUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MixDetailViewModel(
    private val playlistId: Long,
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository
) : ViewModel() {

    val uiState: StateFlow<MixDetailUiState> = playlistRepository.observePlaylistById(playlistId)
        .flatMapLatest { playlist ->
            if (playlist == null) {
                flowOf(MixDetailUiState.Loading)
            } else {
                combine(
                    musicRepository.observeTracks()
                ) { allTracks ->
                    val tracksArray = allTracks.firstOrNull() ?: emptyList()
                    val trackMap = tracksArray.associateBy { it.id }
                    val mixTracks = playlist.trackIds.mapNotNull { trackMap[it] }

                    MixDetailUiState.Success(
                        playlist = playlist,
                        mixTracks = mixTracks,
                        allAvailableTracks = tracksArray
                    )
                }
            }
        }.stateIn(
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

    fun deleteMix() {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }
}
