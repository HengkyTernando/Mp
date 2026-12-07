package com.mp.musicplayer.di

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import com.mp.musicplayer.media.controller.PlayerController
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val mediaModule = module {
    single {
        AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
    }

    single {
        PlayerController(context = androidContext())
    }
}
