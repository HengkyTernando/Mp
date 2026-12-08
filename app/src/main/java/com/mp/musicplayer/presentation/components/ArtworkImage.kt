package com.mp.musicplayer.presentation.components

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.mp.musicplayer.presentation.theme.SurfaceDark
import com.mp.musicplayer.presentation.theme.TextTertiary

/**
 * Lightweight, LazyList-safe artwork image powered by Coil [AsyncImage] (no SubcomposeLayout),
 * with explicit target downsampling, disk/memory caching, and optional RGB_565 decoding.
 */
@Composable
fun TrackArtworkImage(
    albumArtUri: String?,
    contentDescription: String?,
    targetSizePx: Int,
    modifier: Modifier = Modifier,
    @DrawableRes fallbackIconRes: Int? = null,
    fallbackIconSize: Dp = 24.dp,
    fallbackTint: Color = TextTertiary,
    placeholderBackground: Color = SurfaceDark,
    crossfade: Boolean = false,
    useRgb565: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current

    if (albumArtUri == null) {
        Box(
            modifier = modifier.background(placeholderBackground),
            contentAlignment = Alignment.Center
        ) {
            if (fallbackIconRes != null) {
                Icon(
                    painter = painterResource(fallbackIconRes),
                    contentDescription = null,
                    tint = fallbackTint,
                    modifier = Modifier.size(fallbackIconSize)
                )
            }
        }
        return
    }

    val request = remember(context, albumArtUri, targetSizePx, crossfade, useRgb565) {
        ImageRequest.Builder(context)
            .data(albumArtUri)
            .size(targetSizePx)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .allowRgb565(useRgb565)
            .apply {
                if (useRgb565) {
                    bitmapConfig(Bitmap.Config.RGB_565)
                }
                if (crossfade) {
                    crossfade(200)
                } else {
                    crossfade(false)
                }
            }
            .build()
    }

    var showFallback by remember(albumArtUri) { mutableStateOf(true) }

    Box(
        modifier = modifier.background(placeholderBackground),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onSuccess = { showFallback = false },
            onError = { showFallback = true },
            modifier = Modifier.fillMaxSize()
        )

        if (showFallback && fallbackIconRes != null) {
            Icon(
                painter = painterResource(fallbackIconRes),
                contentDescription = null,
                tint = fallbackTint,
                modifier = Modifier.size(fallbackIconSize)
            )
        }
    }
}
