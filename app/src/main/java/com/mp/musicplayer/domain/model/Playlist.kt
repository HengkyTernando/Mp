package com.mp.musicplayer.domain.model

import androidx.compose.runtime.Immutable

/**
 * Domain model representing a user-created local playlist.
 */
@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackIds: List<Long> = emptyList()
)
