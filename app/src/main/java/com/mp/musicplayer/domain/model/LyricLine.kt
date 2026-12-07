package com.mp.musicplayer.domain.model

/**
 * Domain model representing a single line of synced lyric with its timestamp.
 */
data class LyricLine(
    val timestampMs: Long,
    val text: String
)
