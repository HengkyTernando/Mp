package com.mp.musicplayer.presentation.nowplaying

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.data.local.lyrics.LrcRepository
import com.mp.musicplayer.data.local.mediastore.AudioSpecsExtractor
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.PlaylistRepository
import com.mp.musicplayer.media.controller.PlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NowPlayingViewModel(
    private val context: Context,
    private val playerController: PlayerController,
    private val playlistRepository: PlaylistRepository,
    private val lrcRepository: LrcRepository
) : ViewModel() {

    private val lyricsState = MutableStateFlow<List<LyricLine>>(emptyList())
    private val audioSpecState = MutableStateFlow<String?>(null)
    private var loadedTrackId: Long? = null

    val userPlaylists: StateFlow<List<Playlist>> = playlistRepository.observePlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            playerController.playbackState.collect { playback ->
                val track = playback.currentTrack
                if (track != null) {
                    if (track.id != loadedTrackId) {
                        loadedTrackId = track.id
                        lyricsState.value = lrcRepository.getLyricsForTrack(track)
                        viewModelScope.launch(Dispatchers.IO) {
                            val specs = AudioSpecsExtractor.extractSpecs(context, track)
                            withContext(Dispatchers.Main) {
                                audioSpecState.value = specs
                            }
                        }
                    }
                } else {
                    loadedTrackId = null
                    lyricsState.value = emptyList()
                    audioSpecState.value = null
                }
            }
        }
    }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playerController.playbackState,
        playlistRepository.observeFavoriteTrackIds(),
        lyricsState,
        audioSpecState
    ) { playback, favoriteIds, lyrics, audioSpec ->
        val track = playback.currentTrack
        val activeIndex = calculateActiveLyricIndex(lyrics, playback.currentPositionMs)
        NowPlayingUiState(
            currentTrack = track,
            isPlaying = playback.isPlaying,
            currentPositionMs = playback.currentPositionMs,
            durationMs = playback.durationMs,
            shuffleEnabled = playback.shuffleEnabled,
            repeatMode = playback.repeatMode,
            isFavorite = track != null && track.id in favoriteIds,
            lyrics = lyrics,
            activeLyricIndex = activeIndex,
            audioSpec = audioSpec
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NowPlayingUiState()
    )

    private fun calculateActiveLyricIndex(lyrics: List<LyricLine>, positionMs: Long): Int {
        if (lyrics.isEmpty()) return -1
        var index = -1
        for (i in lyrics.indices) {
            if (lyrics[i].timestampMs <= positionMs) {
                index = i
            } else {
                break
            }
        }
        return index
    }

    fun addCurrentTrackToPlaylist(playlistId: Long) {
        val trackId = uiState.value.currentTrack?.id ?: return
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffle: Boolean = false
    ) {
        playerController.playTracks(
            tracks = tracks,
            startIndex = startIndex,
            shuffle = shuffle
        )
    }

    fun togglePlayPause() {
        playerController.togglePlayPause()
    }

    fun skipToNext() {
        playerController.skipToNext()
    }

    fun skipToPrevious() {
        playerController.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        playerController.seekTo(positionMs)
    }

    fun toggleShuffle() {
        playerController.toggleShuffle()
    }

    fun cycleRepeatMode() {
        playerController.cycleRepeatMode()
    }

    fun toggleFavorite() {
        val trackId = uiState.value.currentTrack?.id ?: return
        viewModelScope.launch {
            playlistRepository.toggleFavorite(trackId)
        }
    }
}
