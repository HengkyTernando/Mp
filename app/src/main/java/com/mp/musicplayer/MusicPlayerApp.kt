package com.mp.musicplayer

import android.app.Application
import com.mp.musicplayer.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class MusicPlayerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@MusicPlayerApp)
            modules(appModules)
        }
    }
}
