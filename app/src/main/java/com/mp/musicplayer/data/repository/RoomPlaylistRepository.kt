package com.mp.musicplayer.data.repository

import com.mp.musicplayer.data.local.database.FavoriteDao
import com.mp.musicplayer.data.local.database.FavoriteEntity
import com.mp.musicplayer.data.local.database.PlaylistDao
import com.mp.musicplayer.data.local.database.PlaylistEntity
import com.mp.musicplayer.data.local.database.PlaylistTrackCrossRef
import com.mp.musicplayer.data.mapper.toDomain
import com.mp.musicplayer.domain.model.FavoriteTrack
import com.mp.musicplayer.domain.model.Playlist
import com.mp.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Room-backed implementation of [PlaylistRepository] for local playlists and favorites.
 */
class RoomPlaylistRepository(
    private val playlistDao: PlaylistDao,
    private val favoriteDao: FavoriteDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PlaylistRepository {

    override fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylistsWithTracks()
            .map { playlists -> playlists.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override fun observePlaylistById(playlistId: Long): Flow<Playlist?> =
        playlistDao.observePlaylistWithTracks(playlistId)
            .map { it?.toDomain() }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun createPlaylist(name: String): Long = withContext(ioDispatcher) {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Playlist name must not be blank" }
        playlistDao.insertPlaylist(PlaylistEntity(name = trimmedName))
    }

    override suspend fun renamePlaylist(playlistId: Long, newName: String) = withContext(ioDispatcher) {
        val trimmedName = newName.trim()
        require(trimmedName.isNotEmpty()) { "Playlist name must not be blank" }
        playlistDao.renamePlaylist(playlistId = playlistId, newName = trimmedName)
    }

    override suspend fun deletePlaylist(playlistId: Long) = withContext(ioDispatcher) {
        playlistDao.deletePlaylistById(playlistId)
    }

    override suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) = withContext(ioDispatcher) {
        val nextPosition = playlistDao.getNextPosition(playlistId)
        playlistDao.insertPlaylistTrack(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = nextPosition
            )
        )
    }

    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) = withContext(ioDispatcher) {
        playlistDao.deletePlaylistTrack(playlistId = playlistId, trackId = trackId)
    }

    override fun observeFavorites(): Flow<List<FavoriteTrack>> =
        favoriteDao.observeFavorites()
            .map { favorites -> favorites.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override fun observeFavoriteTrackIds(): Flow<Set<Long>> =
        favoriteDao.observeFavoriteTrackIds()
            .map { it.toSet() }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override fun isFavorite(trackId: Long): Flow<Boolean> =
        favoriteDao.isFavorite(trackId)
            .distinctUntilChanged()

    override suspend fun toggleFavorite(trackId: Long): Boolean = withContext(ioDispatcher) {
        val currentlyFavorite = favoriteDao.isFavoriteOnce(trackId)
        if (currentlyFavorite) {
            favoriteDao.deleteFavoriteByTrackId(trackId)
            false
        } else {
            favoriteDao.insertFavorite(FavoriteEntity(trackId = trackId))
            true
        }
    }
}
