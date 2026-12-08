package com.mp.musicplayer.media.controller

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.mp.musicplayer.domain.model.PlaybackProgress
import com.mp.musicplayer.domain.model.PlaybackState
import com.mp.musicplayer.domain.model.RepeatMode
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.PlaybackController
import com.mp.musicplayer.media.service.PlaybackService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Wrapper around Media3 [MediaController] connected to [PlaybackService].
 * Separates high-frequency [playbackProgress] ticks from structural [playbackState] updates
 * so UI components only recompose when their relevant slice changes.
 */
class PlayerController(
    context: Context
) : PlaybackController {

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _playbackProgress = MutableStateFlow(PlaybackProgress())
    override val playbackProgress: StateFlow<PlaybackProgress> = _playbackProgress.asStateFlow()

    private var mediaController: MediaController? = null
    private val controllerMutex = Mutex()
    private var positionPollingJob: Job? = null
    private var currentQueue: List<Track> = emptyList()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncPlaybackState()
            if (isPlaying) startPositionPolling() else stopPositionPolling()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncPlaybackState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncPlaybackState()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncPlaybackState()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncPlaybackState()
        }
    }

    init {
        scope.launch {
            ensureController()
        }
    }

    override fun playTracks(
        tracks: List<Track>,
        startIndex: Int,
        shuffle: Boolean
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)

        scope.launch {
            val controller = ensureController() ?: return@launch
            currentQueue = tracks
            val mediaItems = withContext(Dispatchers.Default) {
                tracks.map { it.toMediaItem() }
            }

            controller.shuffleModeEnabled = shuffle
            controller.setMediaItems(mediaItems, safeIndex, 0L)
            controller.prepare()
            controller.play()
            syncPlaybackState()
        }
    }

    override fun playTrack(
        track: Track,
        queue: List<Track>
    ) {
        val index = queue.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
        playTracks(tracks = queue, startIndex = index)
    }

    override fun togglePlayPause() {
        scope.launch {
            val controller = ensureController() ?: return@launch
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekTo(0L)
                }
                controller.play()
            }
            syncPlaybackState()
        }
    }

    override fun play() {
        scope.launch {
            ensureController()?.play()
            syncPlaybackState()
        }
    }

    override fun pause() {
        scope.launch {
            ensureController()?.pause()
            syncPlaybackState()
        }
    }

    override fun skipToNext() {
        scope.launch {
            val controller = ensureController() ?: return@launch
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            }
            syncPlaybackState()
        }
    }

    override fun skipToPrevious() {
        scope.launch {
            val controller = ensureController() ?: return@launch
            if (controller.currentPosition > RESTART_THRESHOLD_MS) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
            } else {
                controller.seekTo(0L)
            }
            syncPlaybackState()
        }
    }

    override fun seekTo(positionMs: Long) {
        scope.launch {
            val controller = ensureController() ?: return@launch
            val duration = controller.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
            val clamped = positionMs.coerceIn(0L, duration.coerceAtLeast(0L))
            controller.seekTo(clamped)
            _playbackProgress.update {
                if (it.currentPositionMs == clamped && it.durationMs == duration) it
                else it.copy(currentPositionMs = clamped, durationMs = duration)
            }
        }
    }

    override fun toggleShuffle() {
        scope.launch {
            val controller = ensureController() ?: return@launch
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncPlaybackState()
        }
    }

    override fun cycleRepeatMode() {
        scope.launch {
            val controller = ensureController() ?: return@launch
            controller.repeatMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            syncPlaybackState()
        }
    }

    override fun release() {
        stopPositionPolling()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
        scope.cancel()
    }

    private suspend fun ensureController(): MediaController? {
        mediaController?.let { return it }

        return controllerMutex.withLock {
            mediaController?.let { return@withLock it }

            try {
                val sessionToken = SessionToken(
                    appContext,
                    ComponentName(appContext, PlaybackService::class.java)
                )
                val controller = MediaController.Builder(appContext, sessionToken)
                    .buildAsync()
                    .await()
                controller.addListener(playerListener)
                mediaController = controller
                syncPlaybackState()
                if (controller.isPlaying) {
                    startPositionPolling()
                }
                controller
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun startPositionPolling() {
        if (positionPollingJob?.isActive == true) return
        positionPollingJob = scope.launch {
            while (isActive) {
                // Skip binder polling when no UI observer is subscribed to progress ticks.
                if (_playbackProgress.subscriptionCount.value > 0) {
                    syncPositionOnly()
                }
                delay(POSITION_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = null
    }

    private fun syncPositionOnly() {
        val controller = mediaController ?: return
        val position = controller.currentPosition.coerceAtLeast(0L)
        val duration = controller.duration.takeIf { it > 0L }
            ?: _playbackState.value.currentTrack?.duration
            ?: 0L

        _playbackProgress.update { current ->
            if (current.currentPositionMs == position && current.durationMs == duration) {
                current
            } else {
                PlaybackProgress(currentPositionMs = position, durationMs = duration)
            }
        }
    }

    private fun syncPlaybackState() {
        val controller = mediaController ?: return
        val index = controller.currentMediaItemIndex
        val activeTrack = currentQueue.getOrNull(index)
            ?: controller.currentMediaItem?.let { item ->
                currentQueue.firstOrNull { it.id.toString() == item.mediaId }
            }

        val duration = controller.duration.takeIf { it > 0L }
            ?: activeTrack?.duration
            ?: 0L
        val position = controller.currentPosition.coerceAtLeast(0L)

        _playbackState.value = PlaybackState(
            currentTrack = activeTrack,
            queue = currentQueue,
            currentIndex = index,
            isPlaying = controller.isPlaying,
            currentPositionMs = 0L,
            durationMs = duration,
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                else -> RepeatMode.OFF
            }
        )
        _playbackProgress.value = PlaybackProgress(
            currentPositionMs = position,
            durationMs = duration
        )
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                albumArtUri?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metadata)
            .build()
    }

    companion object {
        private const val POSITION_POLL_INTERVAL_MS = 250L
        private const val RESTART_THRESHOLD_MS = 3_000L
    }
}
