package com.mp.musicplayer.data.local.database

import androidx.room.TypeConverter

/**
 * Room type converters for persisting primitive collections when needed.
 */
class DatabaseConverters {

    @TypeConverter
    fun fromLongList(values: List<Long>): String {
        if (values.isEmpty()) return ""
        return values.joinToString(separator = ",")
    }

    @TypeConverter
    fun toLongList(raw: String): List<Long> {
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }
}
