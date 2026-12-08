package com.mp.musicplayer.presentation.components

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.annotation.RequiresApi
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import coil.size.Dimension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

/**
 * Custom Coil [Fetcher] using [ContentResolver.loadThumbnail] on Android 10+ (API 29+)
 * to decode MediaStore album thumbnails efficiently without relying solely on the deprecated
 * `content://media/external/audio/albumart` stream, plus an in-memory negative cache so
 * tracks without artwork do not repeatedly hit Binder IPC during fast list scrolling.
 */
class AlbumArtFetcher(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null

        val uriKey = uri.toString()
        if (MissingArtCache.isMissing(uriKey)) return@withContext null

        val width = (options.size.width as? Dimension.Pixels)?.px ?: DEFAULT_THUMBNAIL_PX
        val height = (options.size.height as? Dimension.Pixels)?.px ?: DEFAULT_THUMBNAIL_PX
        val size = Size(width, height)

        val bitmap = loadThumbnailSafe(uriKey, size)
        if (bitmap != null) {
            return@withContext DrawableResult(
                drawable = BitmapDrawable(options.context.resources, bitmap),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }

        val stream = runCatching { contentResolver.openInputStream(uri) }.getOrNull()
        if (stream != null) {
            return@withContext SourceResult(
                source = ImageSource(stream.source().buffer(), options.context),
                mimeType = contentResolver.getType(uri),
                dataSource = DataSource.DISK
            )
        }

        MissingArtCache.markMissing(uriKey)
        null
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun loadThumbnailSafe(uriKey: String, size: Size) =
        if (uriKey.startsWith(LEGACY_ALBUM_ART_PREFIX)) {
            val albumId = runCatching { ContentUris.parseId(uri) }.getOrNull()
            val modernAlbumUri = albumId?.takeIf { it > 0L }?.let {
                ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, it)
            }
            modernAlbumUri?.let { runCatching { contentResolver.loadThumbnail(it, size, null) }.getOrNull() }
                ?: runCatching { contentResolver.loadThumbnail(uri, size, null) }.getOrNull()
        } else {
            runCatching { contentResolver.loadThumbnail(uri, size, null) }.getOrNull()
        }

    class Factory(context: Context) : Fetcher.Factory<Uri> {
        private val appContext = context.applicationContext

        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            if (!data.toString().startsWith(MEDIA_URI_PREFIX)) return null
            return AlbumArtFetcher(appContext.contentResolver, data, options)
        }
    }

    private object MissingArtCache {
        private val cache = object : LruCache<String, Boolean>(512) {}

        fun isMissing(uri: String): Boolean = synchronized(cache) {
            cache.get(uri) == true
        }

        fun markMissing(uri: String) {
            synchronized(cache) {
                cache.put(uri, true)
            }
        }
    }

    companion object {
        private const val MEDIA_URI_PREFIX = "content://media/"
        private const val LEGACY_ALBUM_ART_PREFIX = "content://media/external/audio/albumart"
        private const val DEFAULT_THUMBNAIL_PX = 512
    }
}
