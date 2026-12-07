package com.mp.musicplayer.domain.model

/**
 * Domain model representing a track marked as favorite by the user.
 */
data class FavoriteTrack(
    val trackId: Long,
    val addedAt: Long
)
