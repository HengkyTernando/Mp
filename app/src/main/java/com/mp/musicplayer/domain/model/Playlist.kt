package com.mp.musicplayer.domain.model

/**
 * Domain model representing a user-created local playlist.
 */
data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackIds: List<Long> = emptyList()
)
