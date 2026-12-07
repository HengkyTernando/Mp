package com.mp.musicplayer.data.local.database

import androidx.room.Embedded
import androidx.room.Relation

data class PlaylistWithTracks(
    @Embedded
    val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val trackRefs: List<PlaylistTrackCrossRef>
)
