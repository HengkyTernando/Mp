package com.mp.musicplayer.di

import android.content.ContentResolver
import com.mp.musicplayer.data.local.lyrics.LrcRepository
import com.mp.musicplayer.data.local.mediastore.MediaStoreAudioRepository
import com.mp.musicplayer.data.repository.LocalAudioMetadataRepository
import com.mp.musicplayer.data.repository.RoomPlaylistRepository
import com.mp.musicplayer.domain.repository.AudioMetadataRepository
import com.mp.musicplayer.domain.repository.MusicRepository
import com.mp.musicplayer.domain.repository.PlaylistRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

import com.mp.musicplayer.data.remote.LyricsApiService
import com.mp.musicplayer.data.repository.RecentlyPlayedRepository

val repositoryModule = module {
    single<ContentResolver> { androidContext().contentResolver }

    single { RecentlyPlayedRepository(androidContext()) }

    single { LyricsApiService(cacheDir = androidContext().cacheDir) }

    single {
        LrcRepository(
            contentResolver = get(),
            lyricDao = get()
        )
    }

    single<AudioMetadataRepository> {
        LocalAudioMetadataRepository(
            context = androidContext(),
            lrcRepository = get()
        )
    }

    single<MusicRepository> {
        MediaStoreAudioRepository(
            context = androidContext(),
            contentResolver = get()
        )
    }

    single<PlaylistRepository> {
        RoomPlaylistRepository(
            playlistDao = get(),
            favoriteDao = get()
        )
    }
}
