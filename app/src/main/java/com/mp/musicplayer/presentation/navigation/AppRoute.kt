package com.mp.musicplayer.presentation.navigation

import android.net.Uri

object AppRoute {
    const val HOME = "home"
    const val MIX = "mix"
    const val LIBRARY = "library"
    const val FAVORITES = "favorites"
    const val SEARCH = "search"

    const val ARG_ALBUM_ID = "albumId"
    const val ALBUM_DETAIL = "album_detail/{$ARG_ALBUM_ID}"

    const val ARG_PLAYLIST_ID = "playlistId"
    const val PLAYLIST_DETAIL = "playlist_detail/{$ARG_PLAYLIST_ID}"

    const val ARG_ARTIST_NAME = "artistName"
    const val ARTIST_DETAIL = "artist_detail/{$ARG_ARTIST_NAME}"

    fun albumDetail(albumId: Long): String = "album_detail/$albumId"
    fun playlistDetail(playlistId: Long): String = "playlist_detail/$playlistId"
    fun artistDetail(artistName: String): String = "artist_detail/${Uri.encode(artistName)}"
}
