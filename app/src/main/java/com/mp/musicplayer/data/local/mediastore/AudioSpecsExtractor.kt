package com.mp.musicplayer.data.local.mediastore

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.net.toUri
import com.mp.musicplayer.domain.model.Track
import java.util.Locale

/**
 * Utility to extract real audio bitrate (kbps) and sample rate (kHz) using [MediaMetadataRetriever].
 */
object AudioSpecsExtractor {

    fun extractSpecs(context: Context, track: Track?): String? {
        if (track == null) return null

        val retriever = MediaMetadataRetriever()
        return try {
            if (!track.path.isNullOrBlank()) {
                retriever.setDataSource(track.path)
            } else if (track.uri.isNotBlank()) {
                retriever.setDataSource(context, track.uri.toUri())
            } else {
                return null
            }

            val bitrateStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            val sampleRateStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
            } else {
                try {
                    retriever.extractMetadata(38)
                } catch (_: Exception) {
                    null
                }
            }

            val bitrateKbps = bitrateStr?.toIntOrNull()?.let { it / 1000 }
            val sampleRateKHz = sampleRateStr?.toFloatOrNull()?.let { it / 1000f }

            when {
                bitrateKbps != null && sampleRateKHz != null -> {
                    String.format(Locale.US, "🎧 %d kbps • %.1f kHz", bitrateKbps, sampleRateKHz)
                }
                bitrateKbps != null -> {
                    String.format(Locale.US, "🎧 %d kbps", bitrateKbps)
                }
                sampleRateKHz != null -> {
                    String.format(Locale.US, "🎧 %.1f kHz", sampleRateKHz)
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }
}
