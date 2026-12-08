package com.mp.musicplayer.domain.repository

import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.Track

/**
 * Repository contract for extracting audio technical specs and resolving offline lyrics.
 */
interface AudioMetadataRepository {
    suspend fun getLyricsForTrack(track: Track): List<LyricLine>
    suspend fun importLyricsFromUri(trackId: Long, uri: String): List<LyricLine>
    suspend fun getAudioSpecs(track: Track): String?
}
