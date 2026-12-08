package com.mp.musicplayer.domain.model

import androidx.compose.runtime.Immutable

/**
 * Domain model representing a single line of synced lyric with its timestamp.
 */
@Immutable
data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val id: Long = 0L
)
