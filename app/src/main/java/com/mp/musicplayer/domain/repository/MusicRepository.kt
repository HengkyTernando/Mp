package com.mp.musicplayer.domain.repository

import com.mp.musicplayer.domain.model.Track
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for querying local offline audio tracks from MediaStore.
 */
interface MusicRepository {
    fun observeTracks(): Flow<List<Track>>
    fun invalidateCache()
    suspend fun getAllTracks(): List<Track>
    suspend fun getTrackById(trackId: Long): Track?
    suspend fun getTracksByIds(trackIds: List<Long>): List<Track>
    suspend fun getTracksByAlbum(albumId: Long): List<Track>
    suspend fun getTracksByArtist(artist: String): List<Track>
    suspend fun searchTracks(query: String): List<Track>
}
