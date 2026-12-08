package com.mp.musicplayer.data.local.mediastore

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import androidx.core.net.toUri
import com.mp.musicplayer.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Utility to extract audio bitrate (kbps) and sample rate (kHz) using [MediaMetadataRetriever]
 * on [Dispatchers.IO], memoized per track ID in an [LruCache].
 */
object AudioSpecsExtractor {

    private const val NO_SPEC = ""
    private val specsCache = object : LruCache<Long, String>(256) {}

    suspend fun extractSpecs(context: Context, track: Track?): String? = withContext(Dispatchers.IO) {
        if (track == null) return@withContext null

        synchronized(specsCache) {
            specsCache.get(track.id)
        }?.let { cached ->
            return@withContext cached.takeIf { it.isNotEmpty() }
        }

        val appContext = context.applicationContext
        val retriever = MediaMetadataRetriever()
        val result = try {
            if (!track.path.isNullOrBlank()) {
                retriever.setDataSource(track.path)
            } else if (track.uri.isNotBlank()) {
                retriever.setDataSource(appContext, track.uri.toUri())
            } else {
                return@withContext null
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

        synchronized(specsCache) {
            specsCache.put(track.id, result ?: NO_SPEC)
        }
        result
    }
}
