package com.mp.musicplayer.startup

import android.content.Context
import androidx.startup.Initializer
import coil.Coil
import coil.ImageLoaderFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * App Startup initializer that pre-warms lightweight cache directories and Coil setup
 * asynchronously on [Dispatchers.IO] without blocking app launch on the Main thread.
 */
class MediaWarmupInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val imageCacheDir = appContext.cacheDir.resolve("image_cache")
            if (!imageCacheDir.exists()) {
                imageCacheDir.mkdirs()
            }
            val lyricsCacheDir = appContext.cacheDir.resolve("lyrics_http_cache")
            if (!lyricsCacheDir.exists()) {
                lyricsCacheDir.mkdirs()
            }
            if (appContext is ImageLoaderFactory) {
                Coil.imageLoader(appContext)
            }
        }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
