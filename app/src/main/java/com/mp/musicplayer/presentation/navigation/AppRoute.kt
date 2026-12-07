package com.mp.musicplayer.presentation.navigation

object AppRoute {
    const val HOME = "home"
    const val MIX = "mix"
    const val LIBRARY = "library"
    const val SEARCH = "search"

    const val ARG_ALBUM_ID = "albumId"
    const val ALBUM_DETAIL = "album_detail/{$ARG_ALBUM_ID}"

    const val ARG_PLAYLIST_ID = "playlistId"
    const val PLAYLIST_DETAIL = "playlist_detail/{$ARG_PLAYLIST_ID}"

    fun albumDetail(albumId: Long): String = "album_detail/$albumId"
    fun playlistDetail(playlistId: Long): String = "playlist_detail/$playlistId"
}
