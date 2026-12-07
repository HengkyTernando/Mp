package com.mp.musicplayer.data.mapper

import com.mp.musicplayer.data.local.database.FavoriteEntity
import com.mp.musicplayer.data.local.database.PlaylistWithTracks
import com.mp.musicplayer.domain.model.FavoriteTrack
import com.mp.musicplayer.domain.model.Playlist

fun PlaylistWithTracks.toDomain(): Playlist {
    val orderedTrackIds = trackRefs
        .sortedWith(compareBy({ it.position }, { it.addedAt }))
        .map { it.trackId }

    return Playlist(
        id = playlist.id,
        name = playlist.name,
        createdAt = playlist.createdAt,
        trackIds = orderedTrackIds
    )
}

fun FavoriteEntity.toDomain(): FavoriteTrack = FavoriteTrack(
    trackId = trackId,
    addedAt = addedAt
)
