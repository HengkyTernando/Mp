package com.mp.musicplayer.di

import com.mp.musicplayer.presentation.album.AlbumDetailViewModel
import com.mp.musicplayer.presentation.browse.BrowseViewModel
import com.mp.musicplayer.presentation.favorites.FavoritesViewModel
import com.mp.musicplayer.presentation.library.LibraryViewModel
import com.mp.musicplayer.presentation.mix.MixDetailViewModel
import com.mp.musicplayer.presentation.mix.MixViewModel
import com.mp.musicplayer.presentation.nowplaying.NowPlayingViewModel
import com.mp.musicplayer.presentation.search.SearchViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel {
        LibraryViewModel(musicRepository = get())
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
            context = androidContext(),
            playerController = get(),
            playlistRepository = get(),
            lrcRepository = get()
        )
    }
}
