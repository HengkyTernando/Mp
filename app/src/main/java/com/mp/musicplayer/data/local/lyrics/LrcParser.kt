package com.mp.musicplayer.data.local.lyrics

import com.mp.musicplayer.domain.model.LyricLine
import java.io.File
import java.util.regex.Pattern

/**
 * Offline .lrc parser for synchronized lyrics format.
 */
object LrcParser {
    // Matches timestamp format: [mm:ss.xx], [mm:ss.xxx], or [mm:ss:xx]
    private val TIMESTAMP_PATTERN: Pattern = Pattern.compile("\\[(\\d{2,}):(\\d{2})[.:](\\d{2,3})\\]")

    fun parse(lrcContent: String?): List<LyricLine> {
        if (lrcContent.isNullOrBlank()) return emptyList()

        val lyricLines = mutableListOf<LyricLine>()
        val lines = lrcContent.lines()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val matcher = TIMESTAMP_PATTERN.matcher(trimmed)
            val timestamps = mutableListOf<Long>()

            var lastMatchEnd = 0
            while (matcher.find()) {
                val minutes = matcher.group(1)?.toLongOrNull() ?: 0L
                val seconds = matcher.group(2)?.toLongOrNull() ?: 0L
                val millisPartStr = matcher.group(3) ?: "0"

                val millisPart = when (millisPartStr.length) {
                    1 -> (millisPartStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (millisPartStr.toLongOrNull() ?: 0L) * 10L
                    else -> millisPartStr.take(3).toLongOrNull() ?: 0L
                }

                val totalMs = (minutes * 60L * 1000L) + (seconds * 1000L) + millisPart
                timestamps.add(totalMs)
                lastMatchEnd = matcher.end()
            }

            if (timestamps.isNotEmpty()) {
                val text = trimmed.substring(lastMatchEnd).trim()
                for (timestamp in timestamps) {
                    lyricLines.add(LyricLine(timestampMs = timestamp, text = text))
                }
            }
        }

        return lyricLines.sortedBy { it.timestampMs }
    }

    fun parseFile(file: File?): List<LyricLine> {
        return try {
            if (file != null && file.exists() && file.isFile && file.canRead()) {
                parse(file.readText())
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
