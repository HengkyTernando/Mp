package com.mp.musicplayer.domain.model

/**
 * Domain model representing a local music album grouped from device tracks.
 */
data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val albumArtUri: String?,
    val trackCount: Int
)
