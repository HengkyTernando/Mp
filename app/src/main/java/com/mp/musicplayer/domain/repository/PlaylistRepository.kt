package com.mp.musicplayer.domain.repository

import com.mp.musicplayer.domain.model.FavoriteTrack
import com.mp.musicplayer.domain.model.Playlist
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for managing local playlists and favorite tracks in Room.
 */
interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    fun observePlaylistById(playlistId: Long): Flow<Playlist?>
    suspend fun createPlaylist(name: String): Long
    suspend fun renamePlaylist(playlistId: Long, newName: String)
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long)
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)
    fun observeFavorites(): Flow<List<FavoriteTrack>>
    fun observeFavoriteTrackIds(): Flow<Set<Long>>
    fun isFavorite(trackId: Long): Flow<Boolean>
    suspend fun toggleFavorite(trackId: Long): Boolean
}
