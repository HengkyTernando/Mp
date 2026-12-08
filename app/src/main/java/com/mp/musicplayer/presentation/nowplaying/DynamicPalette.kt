package com.mp.musicplayer.presentation.nowplaying

import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.mp.musicplayer.presentation.theme.SurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object DominantColorCache {
    private val cache = object : LruCache<String, Int>(128) {}

    fun get(uri: String): Color? = synchronized(cache) {
        cache.get(uri)?.let { Color(it) }
    }

    fun put(uri: String, argb: Int) {
        synchronized(cache) {
            cache.put(uri, argb)
        }
    }
}

/**
 * Extracts and animates a dominant color from [albumArtUri] off the Main thread:
 * bitmap decode on [Dispatchers.IO], [Palette] generation on [Dispatchers.Default],
 * and memoized in [DominantColorCache] so recompositions never re-extract.
 */
@Composable
fun rememberDominantColor(
    albumArtUri: String?,
    fallbackColor: Color = SurfaceElevated
): State<Color> {
    val context = LocalContext.current
    val initialColor = remember(albumArtUri, fallbackColor) {
        if (albumArtUri != null) {
            DominantColorCache.get(albumArtUri) ?: fallbackColor
        } else {
            fallbackColor
        }
    }
    var targetColor by remember(albumArtUri, fallbackColor) { mutableStateOf(initialColor) }

    LaunchedEffect(albumArtUri) {
        if (albumArtUri == null) {
            targetColor = fallbackColor
            return@LaunchedEffect
        }

        DominantColorCache.get(albumArtUri)?.let { cached ->
            targetColor = cached
            return@LaunchedEffect
        }

        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val loader = context.applicationContext.imageLoader
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(albumArtUri)
                    .allowHardware(false)
                    .size(128)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()

                val result = loader.execute(request) as? SuccessResult
                (result?.drawable as? BitmapDrawable)?.bitmap
            }.getOrNull()
        }

        if (bitmap == null) {
            targetColor = fallbackColor
            return@LaunchedEffect
        }

        val extractedArgb = withContext(Dispatchers.Default) {
            runCatching {
                val palette = Palette.from(bitmap)
                    .maximumColorCount(16)
                    .generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.darkVibrantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.dominantSwatch
                swatch?.rgb
            }.getOrNull()
        }

        if (extractedArgb != null) {
            DominantColorCache.put(albumArtUri, extractedArgb)
            targetColor = Color(extractedArgb)
        } else {
            targetColor = fallbackColor
        }
    }

    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 350),
        label = "DominantAlbumColor"
    )
}
