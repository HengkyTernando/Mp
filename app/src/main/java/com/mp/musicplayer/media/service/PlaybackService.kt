package com.mp.musicplayer.media.service

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.koin.android.ext.android.inject

/**
 * Foreground Media3 service hosting ExoPlayer and MediaSession for offline audio playback.
 * Configured with [DefaultAudioSink] (enableFloatOutput = true) for high-resolution 24-bit/32-bit
 * float PCM FLAC decoding without quality loss or 16-bit truncation.
 */
class PlaybackService : MediaSessionService() {

    private val audioAttributes: AudioAttributes by inject()

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        activeServiceInstance = this

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(true)
                    .setEnableAudioTrackPlaybackParams(true)
                    .build()
            }
        }.apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        }

        val exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (activeServiceInstance == this) {
            activeServiceInstance = null
        }
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeServiceInstance: PlaybackService? = null

        @OptIn(UnstableApi::class)
        fun setPreferredAudioDevice(deviceInfo: AudioDeviceInfo?) {
            val currentPlayer = activeServiceInstance?.player
            android.util.Log.d("AudioRoute", "PlaybackService.setPreferredAudioDevice: ${deviceInfo?.productName} (type=${deviceInfo?.type}), playerNull=${currentPlayer == null}")
            val success = currentPlayer?.setPreferredAudioDevice(deviceInfo) ?: false
            android.util.Log.d("AudioRoute", "ExoPlayer setPreferredAudioDevice success = $success")
        }
    }
}
