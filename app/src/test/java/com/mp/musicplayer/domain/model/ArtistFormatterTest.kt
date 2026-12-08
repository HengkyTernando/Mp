package com.mp.musicplayer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistFormatterTest {

    @Test
    fun formatArtists_replacesTildeWithCommaAndSpace() {
        val raw = ".Feast~Sir Dandy"
        assertEquals(".Feast, Sir Dandy", raw.formatArtists())
    }

    @Test
    fun formatArtists_replacesMultipleTildes() {
        val raw = "My Chemical Romance~Jimmy Hoyson~Doug"
        assertEquals("My Chemical Romance, Jimmy Hoyson, Doug", raw.formatArtists())
    }

    @Test
    fun formatArtists_replacesSlashAndSemicolon() {
        val raw = "Artist 1 / Artist 2 ; Artist 3"
        assertEquals("Artist 1, Artist 2, Artist 3", raw.formatArtists())
    }

    @Test
    fun formatArtists_trimsWhitespace() {
        val raw = "  .Feast  ~   Sir Dandy  "
        assertEquals(".Feast, Sir Dandy", raw.formatArtists())
    }

    @Test
    fun formatArtists_handlesNullAndEmpty() {
        val nullStr: String? = null
        assertEquals("Unknown Artist", nullStr.formatArtists())
        assertEquals("", "".formatArtists(""))
    }
}
