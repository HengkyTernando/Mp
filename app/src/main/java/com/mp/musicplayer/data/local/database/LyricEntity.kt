package com.mp.musicplayer.data.local.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lyrics")
data class LyricEntity(
    @PrimaryKey
    val trackId: Long,
    val lrcContent: String,
    val updatedAt: Long = System.currentTimeMillis()
)
