package com.mp.musicplayer.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.data.repository.RecentlyPlayedRepository
import com.mp.musicplayer.domain.model.Album
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.presentation.browse.BrowseUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val musicRepository: MusicRepository,
    recentlyPlayedRepository: RecentlyPlayedRepository
) : ViewModel() {

    private val tracksFlow = musicRepository.observeTracks()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            replay = 1
        )

    val uiState: StateFlow<BrowseUiState> = tracksFlow
        .map { tracks ->
            if (tracks.isEmpty()) {
                BrowseUiState.Empty
            } else {
                val albums = tracks.groupBy { it.albumId }
                    .map { (albumId, albumTracks) ->
                        val sampleTrack = albumTracks.first()
                        Album(
                            id = albumId,
                            title = sampleTrack.album,
                            artist = sampleTrack.artist,
                            albumArtUri = albumTracks.firstNotNullOfOrNull { it.albumArtUri },
                            trackCount = albumTracks.size
                        )
                    }
                    .sortedBy { it.title.lowercase() }
                BrowseUiState.Success(albums)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BrowseUiState.Loading
        )

    val recentlyPlayedTracks: StateFlow<List<Track>> = combine(
        recentlyPlayedRepository.recentlyPlayedIds,
        tracksFlow
    ) { ids, tracks ->
        if (tracks.isEmpty()) return@combine emptyList()

        if (ids.isEmpty()) {
            // Default to first 5 tracks if no history exists yet
            tracks.take(5)
        } else {
            val trackMap = tracks.associateBy { it.id }
            val matched = ids.mapNotNull { trackMap[it] }
            if (matched.isEmpty()) tracks.take(5) else matched.take(5)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            viewModelScope.launch {
                musicRepository.invalidateCache()
                musicRepository.getAllTracks()
            }
        }
    }
}
