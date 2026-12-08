package com.mp.musicplayer.di

import com.mp.musicplayer.presentation.album.AlbumDetailViewModel
import com.mp.musicplayer.presentation.artist.ArtistDetailViewModel
import com.mp.musicplayer.presentation.browse.BrowseViewModel
import com.mp.musicplayer.presentation.favorites.FavoritesViewModel
import com.mp.musicplayer.presentation.home.HomeViewModel
import com.mp.musicplayer.presentation.library.LibraryViewModel
import com.mp.musicplayer.presentation.mix.MixDetailViewModel
import com.mp.musicplayer.presentation.mix.MixViewModel
import com.mp.musicplayer.presentation.nowplaying.NowPlayingViewModel
import com.mp.musicplayer.presentation.search.SearchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel {
        HomeViewModel(
            musicRepository = get(),
            recentlyPlayedRepository = get()
        )
    }

    viewModel {
        LibraryViewModel(
            musicRepository = get(),
            playlistRepository = get()
        )
    }

    viewModel {
        BrowseViewModel(musicRepository = get())
    }

    viewModel { (albumId: Long) ->
        AlbumDetailViewModel(
            albumId = albumId,
            musicRepository = get()
        )
    }

    viewModel { (artistName: String) ->
        ArtistDetailViewModel(
            artistName = artistName,
            musicRepository = get()
        )
    }

    viewModel {
        MixViewModel(playlistRepository = get())
    }

    viewModel { (playlistId: Long) ->
        MixDetailViewModel(
            playlistId = playlistId,
            playlistRepository = get(),
            musicRepository = get()
        )
    }

    viewModel {
        FavoritesViewModel(
            musicRepository = get(),
            playlistRepository = get()
        )
    }

    viewModel {
        SearchViewModel(musicRepository = get())
    }

    viewModel {
        NowPlayingViewModel(
            playerController = get(),
            playlistRepository = get(),
            audioMetadataRepository = get(),
            lrcRepository = get(),
            lyricsApiService = get(),
            recentlyPlayedRepository = get()
        )
    }
}
