package com.mp.musicplayer.data.repository

import android.content.Context
import androidx.core.net.toUri
import com.mp.musicplayer.data.local.lyrics.LrcRepository
import com.mp.musicplayer.data.local.mediastore.AudioSpecsExtractor
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.AudioMetadataRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local implementation of [AudioMetadataRepository] delegating lyrics to [LrcRepository]
 * and audio metadata extraction to [AudioSpecsExtractor] off the main thread.
 */
class LocalAudioMetadataRepository(
    context: Context,
    private val lrcRepository: LrcRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AudioMetadataRepository {

    private val appContext: Context = context.applicationContext

    override suspend fun getLyricsForTrack(track: Track): List<LyricLine> =
        lrcRepository.getLyricsForTrack(track)

    override suspend fun importLyricsFromUri(trackId: Long, uri: String): List<LyricLine> =
        lrcRepository.importLyricsFromSafUri(trackId = trackId, safUri = uri.toUri())

    override suspend fun getAudioSpecs(track: Track): String? = withContext(ioDispatcher) {
        AudioSpecsExtractor.extractSpecs(appContext, track)
    }
}
