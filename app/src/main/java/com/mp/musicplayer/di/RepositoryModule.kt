package com.mp.musicplayer.di

import android.content.ContentResolver

import com.mp.musicplayer.data.local.lyrics.LrcRepository
import com.mp.musicplayer.data.local.mediastore.MediaStoreAudioRepository
import com.mp.musicplayer.data.repository.RoomPlaylistRepository
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.domain.repository.PlaylistRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val repositoryModule = module {
    single<ContentResolver> { androidContext().contentResolver }

    single { LrcRepository() }

    single<MusicRepository> {
        MediaStoreAudioRepository(contentResolver = get())
    }

    single<PlaylistRepository> {
        RoomPlaylistRepository(
            playlistDao = get(),
            favoriteDao = get()
        )
    }
}
