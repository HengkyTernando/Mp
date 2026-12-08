package com.mp.musicplayer.domain.model

/**
 * Utility extension functions for formatting artist metadata strings.
 * Replaces multi-artist delimiters (`~`, `/`, `;`) with clean comma-and-space separation (", ").
 *
 * Examples:
 * - ".Feast~Sir Dandy" -> ".Feast, Sir Dandy"
 * - "My Chemical Romance~Jimmy Hoyson~Doug" -> "My Chemical Romance, Jimmy Hoyson, Doug"
 */
fun String?.formatArtists(fallback: String = "Unknown Artist"): String {
    if (this.isNullOrBlank()) return fallback
    val delimiters = Regex("[~/;]+")
    val names = this.split(delimiters)
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    return if (names.isEmpty()) {
        fallback
    } else {
        names.joinToString(", ")
    }
}

/** Helper extension property for formatted artist name on [Track]. */
val Track.formattedArtist: String get() = artist.formatArtists()

/** Helper extension property for formatted artist name on [Album]. */
val Album.formattedArtist: String get() = artist.formatArtists()
