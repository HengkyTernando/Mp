package com.mp.musicplayer.presentation.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.data.local.lyrics.LrcRepository
import com.mp.musicplayer.data.remote.LyricsApiService
import com.mp.musicplayer.data.repository.RecentlyPlayedRepository
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.AudioMetadataRepository
import com.mp.musicplayer.domain.repository.PlaybackController
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NowPlayingViewModel(
    private val playerController: PlaybackController,
    private val playlistRepository: PlaylistRepository,
    private val audioMetadataRepository: AudioMetadataRepository,
    private val lrcRepository: LrcRepository,
    private val lyricsApiService: LyricsApiService,
    private val recentlyPlayedRepository: RecentlyPlayedRepository
) : ViewModel() {

    private data class TrackMetadata(
        val trackId: Long? = null,
        val lyrics: List<LyricLine> = emptyList(),
        val audioSpec: String? = null
    )

    private val lyricsRefreshTrigger = MutableStateFlow(0)
    private val isFetchingLyrics = MutableStateFlow(false)
    private val lyricsError = MutableStateFlow<String?>(null)

    val userPlaylists: StateFlow<List<Playlist>> = playlistRepository.observePlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    // flatMapLatest cancels in-flight metadata/lyrics loads when the user skips tracks rapidly.
    private val trackMetadataFlow: Flow<TrackMetadata> = combine(
        playerController.playbackState
            .map { it.currentTrack }
            .distinctUntilChangedBy { it?.id },
        lyricsRefreshTrigger
    ) { track, _ -> track }
        .flatMapLatest { track ->
            flow {
                if (track == null) {
                    emit(TrackMetadata())
                    return@flow
                }

                recentlyPlayedRepository.addRecentlyPlayed(track.id)

                // Clear stale specs/lyrics immediately while loading the new track.
                emit(TrackMetadata(trackId = track.id))

                val loaded = coroutineScope {
                    val lyricsDeferred = async { audioMetadataRepository.getLyricsForTrack(track) }
                    val specsDeferred = async { audioMetadataRepository.getAudioSpecs(track) }
                    TrackMetadata(
                        trackId = track.id,
                        lyrics = lyricsDeferred.await(),
                        audioSpec = specsDeferred.await()
                    )
                }
                emit(loaded)
            }
        }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playerController.playbackState,
        playlistRepository.observeFavoriteTrackIds(),
        trackMetadataFlow,
        isFetchingLyrics,
        lyricsError
    ) { playback, favoriteIds, metadata, fetching, error ->
        val track = playback.currentTrack
        val validLyrics = if (track != null && metadata.trackId == track.id) metadata.lyrics else emptyList()
        val validSpec = if (track != null && metadata.trackId == track.id) metadata.audioSpec else null
        val activeIndex = calculateActiveLyricIndex(validLyrics, playback.currentPositionMs)

        NowPlayingUiState(
            currentTrack = track,
            isPlaying = playback.isPlaying,
            currentPositionMs = playback.currentPositionMs,
            durationMs = playback.durationMs,
            shuffleEnabled = playback.shuffleEnabled,
            repeatMode = playback.repeatMode,
            isFavorite = track != null && track.id in favoriteIds,
            lyrics = validLyrics,
            activeLyricIndex = activeIndex,
            audioSpec = validSpec,
            isFetchingLyrics = fetching,
            lyricsError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NowPlayingUiState()
    )

    private fun calculateActiveLyricIndex(lyrics: List<LyricLine>, positionMs: Long): Int {
        if (lyrics.isEmpty() || lyrics.all { it.timestampMs < 0L }) return -1
        var index = -1
        for (i in lyrics.indices) {
            val timestamp = lyrics[i].timestampMs
            if (timestamp in 0L..positionMs) {
                index = i
            } else if (timestamp > positionMs) {
                break
            }
        }
        return index
    }

    fun fetchLyricsFromApi() {
        val track = uiState.value.currentTrack ?: return
        viewModelScope.launch {
            isFetchingLyrics.value = true
            lyricsError.value = null

            val durationSec = if (track.duration > 0) track.duration / 1000L else null
            val result = lyricsApiService.searchLyrics(
                trackName = track.title,
                artistName = track.artist,
                albumName = track.album,
                durationSec = durationSec
            )

            result.onSuccess { response ->
                isFetchingLyrics.value = false
                val lrcContent = when {
                    !response.syncedLyrics.isNullOrBlank() -> response.syncedLyrics
                    !response.plainLyrics.isNullOrBlank() -> response.plainLyrics
                    else -> null
                }

                if (!lrcContent.isNullOrBlank()) {
                    val parsed = lrcRepository.saveLyricsToRoom(track.id, lrcContent)
                    if (parsed.isNotEmpty()) {
                        lyricsRefreshTrigger.value += 1
                    } else {
                        lyricsError.value = "Lirik tidak ditemukan di LRCLIB"
                    }
                } else {
                    lyricsError.value = "Lirik tidak ditemukan di LRCLIB"
                }
            }.onFailure { error ->
                isFetchingLyrics.value = false
                lyricsError.value = error.message ?: "Lirik tidak ditemukan di LRCLIB"
            }
        }
    }

    fun importLyricsFromUri(uri: String) {
        val trackId = uiState.value.currentTrack?.id ?: return
        viewModelScope.launch {
            val imported = audioMetadataRepository.importLyricsFromUri(trackId = trackId, uri = uri)
            if (imported.isNotEmpty()) {
                lyricsRefreshTrigger.value += 1
            }
        }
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
