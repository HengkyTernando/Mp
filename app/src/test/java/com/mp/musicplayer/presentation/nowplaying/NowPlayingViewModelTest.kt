package com.mp.musicplayer.presentation.nowplaying

import com.mp.musicplayer.domain.model.FavoriteTrack
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.PlaybackProgress
import com.mp.musicplayer.domain.model.PlaybackState
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.AudioMetadataRepository
import com.mp.musicplayer.domain.repository.PlaybackController
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NowPlayingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_whenTrackPlays_exposesTrackLyricsSpecsAndActiveLine() = runTest(testDispatcher) {
        val track = Track(
            id = 101L,
            title = "Midnight Echoes",
            artist = "Kyy & The Waves",
            album = "Nightfall",
            albumId = 10L,
            duration = 200_000L,
            uri = "content://media/external/audio/media/101",
            albumArtUri = null
        )

        val playbackController = FakePlaybackController(
            PlaybackState(
                currentTrack = track,
                queue = listOf(track),
                currentIndex = 0,
                isPlaying = true,
                currentPositionMs = 15_000L,
                durationMs = 200_000L
            )
        )
        val playlistRepository = FakePlaylistRepository(initialFavoriteIds = setOf(101L))
        val metadataRepository = FakeAudioMetadataRepository(
            lyricsByTrackId = mapOf(
                101L to listOf(
                    LyricLine(5_000L, "Line 1"),
                    LyricLine(12_000L, "Line 2"),
                    LyricLine(25_000L, "Line 3")
                )
            ),
            specsByTrackId = mapOf(101L to "🎧 320 kbps • 44.1 kHz")
        )

        val viewModel = NowPlayingViewModel(
            playerController = playbackController,
            playlistRepository = playlistRepository,
            audioMetadataRepository = metadataRepository
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        val lyricJob = launch { viewModel.activeLyricIndex.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(track, state.currentTrack)
        assertTrue(state.isPlaying)
        assertTrue(state.isFavorite)
        assertEquals(3, state.lyrics.size)
        assertEquals(1, viewModel.activeLyricIndex.value)
        assertEquals("🎧 320 kbps • 44.1 kHz", state.audioSpec)

        collectJob.cancel()
        lyricJob.cancel()
    }

    @Test
    fun toggleFavorite_updatesUiStateFavoriteFlag() = runTest(testDispatcher) {
        val track = Track(
            id = 202L,
            title = "Sunday Night",
            artist = "The Midnight Collective",
            album = "After Hours",
            duration = 180_000L,
            uri = "content://media/external/audio/media/202",
            albumArtUri = null
        )
        val playbackController = FakePlaybackController(
            PlaybackState(currentTrack = track, durationMs = 180_000L)
        )
        val playlistRepository = FakePlaylistRepository()
        val metadataRepository = FakeAudioMetadataRepository()

        val viewModel = NowPlayingViewModel(
            playerController = playbackController,
            playlistRepository = playlistRepository,
            audioMetadataRepository = metadataRepository
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isFavorite)

        viewModel.toggleFavorite()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isFavorite)

        viewModel.toggleFavorite()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isFavorite)

        collectJob.cancel()
    }

    @Test
    fun importLyricsFromUri_refreshesLyricsInUiState() = runTest(testDispatcher) {
        val track = Track(
            id = 303L,
            title = "Dreamwave",
            artist = "Synth Artist",
            album = "Neon",
            duration = 150_000L,
            uri = "content://media/external/audio/media/303",
            albumArtUri = null
        )
        val playbackController = FakePlaybackController(
            PlaybackState(currentTrack = track, currentPositionMs = 2_000L, durationMs = 150_000L)
        )
        val playlistRepository = FakePlaylistRepository()
        val metadataRepository = FakeAudioMetadataRepository()

        val viewModel = NowPlayingViewModel(
            playerController = playbackController,
            playlistRepository = playlistRepository,
            audioMetadataRepository = metadataRepository
        )

        val collectJob = launch { viewModel.uiState.collect {} }
        val lyricJob = launch { viewModel.activeLyricIndex.collect {} }
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.lyrics.isEmpty())

        viewModel.importLyricsFromUri("content://saf/sample.lrc")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.lyrics.size)
        assertEquals("Imported lyric line", state.lyrics.first().text)
        assertEquals(0, viewModel.activeLyricIndex.value)

        collectJob.cancel()
        lyricJob.cancel()
    }

    private class FakePlaybackController(
        initialState: PlaybackState = PlaybackState()
    ) : PlaybackController {
        private val _playbackState = MutableStateFlow(initialState)
        override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

        private val _playbackProgress = MutableStateFlow(
            PlaybackProgress(
                currentPositionMs = initialState.currentPositionMs,
                durationMs = initialState.durationMs
            )
        )
        override val playbackProgress: StateFlow<PlaybackProgress> = _playbackProgress.asStateFlow()

        override fun playTracks(tracks: List<Track>, startIndex: Int, shuffle: Boolean) = Unit
        override fun playTrack(track: Track, queue: List<Track>) = Unit
        override fun togglePlayPause() = Unit
        override fun play() = Unit
        override fun pause() = Unit
        override fun skipToNext() = Unit
        override fun skipToPrevious() = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun toggleShuffle() = Unit
        override fun cycleRepeatMode() = Unit
        override fun release() = Unit
    }

    private class FakePlaylistRepository(
        initialFavoriteIds: Set<Long> = emptySet()
    ) : PlaylistRepository {
        private val favoriteIds = MutableStateFlow(initialFavoriteIds)
        private val playlists = MutableStateFlow<List<Playlist>>(emptyList())

        override fun observePlaylists(): Flow<List<Playlist>> = playlists.asStateFlow()
        override fun observePlaylistById(playlistId: Long): Flow<Playlist?> =
            playlists.map { list -> list.firstOrNull { it.id == playlistId } }
        override suspend fun createPlaylist(name: String): Long = 1L
        override suspend fun renamePlaylist(playlistId: Long, newName: String) = Unit
        override suspend fun deletePlaylist(playlistId: Long) = Unit
        override suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) = Unit
        override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) = Unit
        override fun observeFavorites(): Flow<List<FavoriteTrack>> =
            favoriteIds.map { ids -> ids.map { FavoriteTrack(it, 0L) } }
        override fun observeFavoriteTrackIds(): Flow<Set<Long>> = favoriteIds.asStateFlow()
        override fun isFavorite(trackId: Long): Flow<Boolean> =
            favoriteIds.map { trackId in it }
        override suspend fun toggleFavorite(trackId: Long): Boolean {
            val updated = favoriteIds.value.toMutableSet()
            val added = if (trackId in updated) {
                updated.remove(trackId)
                false
            } else {
                updated.add(trackId)
                true
            }
            favoriteIds.value = updated
            return added
        }
    }

    private class FakeAudioMetadataRepository(
        lyricsByTrackId: Map<Long, List<LyricLine>> = emptyMap(),
        private val specsByTrackId: Map<Long, String?> = emptyMap()
    ) : AudioMetadataRepository {
        private val lyricsStore = lyricsByTrackId.toMutableMap()

        override suspend fun getLyricsForTrack(track: Track): List<LyricLine> =
            lyricsStore[track.id].orEmpty()

        override suspend fun importLyricsFromUri(trackId: Long, uri: String): List<LyricLine> {
            val imported = listOf(LyricLine(1_000L, "Imported lyric line"))
            lyricsStore[trackId] = imported
            return imported
        }

        override suspend fun getAudioSpecs(track: Track): String? =
            specsByTrackId[track.id]
    }
}
