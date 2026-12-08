package com.mp.musicplayer.domain.model

import androidx.compose.runtime.Immutable

/**
 * Domain model representing a local audio track scanned from device storage.
 */
@Immutable
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = 0L,
    val duration: Long,
    val uri: String,
    val albumArtUri: String?,
    val trackNumber: Int = 0,
    val path: String? = null
)
