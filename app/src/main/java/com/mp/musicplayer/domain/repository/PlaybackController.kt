package com.mp.musicplayer.domain.repository

import com.mp.musicplayer.domain.model.PlaybackProgress
import com.mp.musicplayer.domain.model.PlaybackState
import com.mp.musicplayer.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

/**
 * Abstraction for controlling offline audio playback and observing reactive playback state.
 */
interface PlaybackController {
    val playbackState: StateFlow<PlaybackState>
    val playbackProgress: StateFlow<PlaybackProgress>

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false)
    fun playTrack(track: Track, queue: List<Track> = listOf(track))
    fun togglePlayPause()
    fun play()
    fun pause()
    fun skipToNext()
    fun skipToPrevious()
    fun seekTo(positionMs: Long)
    fun toggleShuffle()
    fun cycleRepeatMode()
    fun release()
}
