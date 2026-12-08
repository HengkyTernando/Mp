package com.mp.musicplayer.data.local.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parse_standardSyncedTimestamps_returnsSortedLyricLines() {
        val lrc = """
            [00:12.50]Second line
            [00:05.00]First line
            [01:02.125]Third line
            [01:15:30]Fourth line
        """.trimIndent()

        val result = LrcParser.parse(lrc)

        assertEquals(4, result.size)
        assertEquals(5_000L, result[0].timestampMs)
        assertEquals("First line", result[0].text)
        assertEquals(12_500L, result[1].timestampMs)
        assertEquals("Second line", result[1].text)
        assertEquals(62_125L, result[2].timestampMs)
        assertEquals("Third line", result[2].text)
        assertEquals(75_300L, result[3].timestampMs)
        assertEquals("Fourth line", result[3].text)
    }

    @Test
    fun parse_multiTimestampLine_duplicatesLyricPerTimestamp() {
        val lrc = "[00:10.00][00:45.00]Chorus line"

        val result = LrcParser.parse(lrc)

        assertEquals(2, result.size)
        assertEquals(10_000L, result[0].timestampMs)
        assertEquals("Chorus line", result[0].text)
        assertEquals(45_000L, result[1].timestampMs)
        assertEquals("Chorus line", result[1].text)
    }

    @Test
    fun parse_nullOrBlank_returnsEmptyList() {
        assertTrue(LrcParser.parse(null).isEmpty())
        assertTrue(LrcParser.parse("   \n  ").isEmpty())
    }

    @Test
    fun parseFlexible_plainLyricsWithoutTimestamps_returnsUnsyncedLines() {
        val plain = """
            Line one
            
            Line two
        """.trimIndent()

        val result = LrcParser.parseFlexible(plain)

        assertEquals(2, result.size)
        assertEquals(-1L, result[0].timestampMs)
        assertEquals("Line one", result[0].text)
        assertEquals(-1L, result[1].timestampMs)
        assertEquals("Line two", result[1].text)
    }
}
