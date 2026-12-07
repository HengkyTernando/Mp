package com.mp.musicplayer.presentation.nowplaying

import android.graphics.drawable.BitmapDrawable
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
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.mp.musicplayer.presentation.theme.SurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts and animates a dominant color from [albumArtUri] using AndroidX Palette.
 */
@Composable
fun rememberDominantColor(
    albumArtUri: String?,
    fallbackColor: Color = SurfaceElevated
): State<Color> {
    val context = LocalContext.current
    var targetColor by remember(albumArtUri) { mutableStateOf(fallbackColor) }

    LaunchedEffect(albumArtUri) {
        if (albumArtUri == null) {
            targetColor = fallbackColor
            return@LaunchedEffect
        }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(albumArtUri)
                    .allowHardware(false)
                    .size(200)
                    .build()

                val result = loader.execute(request) as? SuccessResult
                val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
                val palette = Palette.from(bitmap).generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.darkVibrantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.dominantSwatch

                swatch?.rgb?.let { Color(it) }
            }.getOrNull()
        }

        targetColor = extracted ?: fallbackColor
    }

    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 500),
        label = "DominantAlbumColor"
    )
}
