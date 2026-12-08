package com.mp.musicplayer.presentation.nowplaying.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mp.musicplayer.R
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.presentation.components.TrackArtworkImage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun SyncedLyricsSheet(
    lyrics: List<LyricLine>,
    activeLyricIndexFlow: StateFlow<Int>,
    trackTitle: String,
    trackArtist: String,
    isFetchingLyrics: Boolean,
    lyricsError: String?,
    onClose: () -> Unit,
    onSearchOnlineLyrics: () -> Unit,
    onImportLyrics: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    albumArtUri: String? = null,
    isFavorite: Boolean = false,
    blurEnabled: Boolean = true,
    onToggleFavorite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onShowOptions: (() -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = remember(density, configuration.screenHeightDp) {
        with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val collapseSheet: () -> Unit = remember(coroutineScope, screenHeightPx, onClose) {
        {
            coroutineScope.launch {
                animate(
                    initialValue = dragOffsetY,
                    targetValue = screenHeightPx,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) { value, _ -> dragOffsetY = value }
                onClose()
            }
        }
    }

    BackHandler(enabled = true) {
        collapseSheet()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .graphicsLayer {
                val totalProgress = (dragOffsetY / screenHeightPx).coerceIn(0f, 1f)
                translationY = dragOffsetY
                val overlayScale = 1.0f - (totalProgress * 0.10f)
                scaleX = overlayScale
                scaleY = overlayScale
                alpha = 1.0f - (totalProgress * 0.50f)
            }
            .pointerInput(screenHeightPx) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        coroutineScope.launch {
                            val thresholdY = screenHeightPx * 0.25f
                            if (dragOffsetY > thresholdY) {
                                animate(
                                    initialValue = dragOffsetY,
                                    targetValue = screenHeightPx,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ) { value, _ -> dragOffsetY = value }
                                onClose()
                            } else {
                                animate(
                                    initialValue = dragOffsetY,
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        stiffness = Spring.StiffnessMediumLow,
                                        dampingRatio = Spring.DampingRatioLowBouncy
                                    )
                                ) { value, _ -> dragOffsetY = value }
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            animate(
                                initialValue = dragOffsetY,
                                targetValue = 0f,
                                animationSpec = spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = Spring.DampingRatioLowBouncy
                                )
                            ) { value, _ -> dragOffsetY = value }
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 8.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
                    .align(Alignment.CenterHorizontally)
            )

            // Header matching screenshot layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackArtworkImage(
                        albumArtUri = albumArtUri,
                        contentDescription = trackTitle,
                        targetSizePx = 120,
                        fallbackIconRes = R.drawable.ic_music_note,
                        fallbackIconSize = 18.dp,
                        crossfade = false,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = trackTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = trackArtist,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onAddToPlaylist != null) {
                        IconButton(onClick = onAddToPlaylist) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = "Add to Playlist",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (onToggleFavorite != null) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                painter = painterResource(
                                    if (isFavorite) R.drawable.ic_star else R.drawable.ic_star_border
                                ),
                                contentDescription = "Favorite",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (onShowOptions != null) {
                        IconButton(onClick = onShowOptions) {
                            Icon(
                                painter = painterResource(R.drawable.ic_more_vert),
                                contentDescription = "Options",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(onClick = collapseSheet) {
                        Icon(
                            painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                            contentDescription = "Close Lyrics",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isFetchingLyrics -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Mencari lirik dari LRCLIB...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                lyrics.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(R.drawable.ic_format_quote),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.40f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = lyricsError ?: "Belum Ada Lirik",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Cari lirik secara online dari LRCLIB atau import file .lrc lokal ke aplikasi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.70f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = onSearchOnlineLyrics,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_cloud_download),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Cari Lirik Online (LRCLIB)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            TextButton(onClick = onImportLyrics) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_file_open),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tambah Lirik Lokal (.lrc)",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                else -> {
                    val activeLyricIndex by activeLyricIndexFlow.collectAsStateWithLifecycle()
                    val listState = rememberLazyListState()
                    val isDragged by listState.interactionSource.collectIsDraggedAsState()
                    var isManualScrolled by remember { mutableStateOf(false) }

                    LaunchedEffect(isDragged) {
                        if (isDragged) {
                            isManualScrolled = true
                        }
                    }

                    LaunchedEffect(activeLyricIndex) {
                        if (!isManualScrolled && activeLyricIndex in lyrics.indices) {
                            listState.animateScrollToItem(
                                index = activeLyricIndex,
                                scrollOffset = -220
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 24.dp, bottom = 220.dp)
                        ) {
                            itemsIndexed(
                                items = lyrics,
                                key = { _, lyricLine -> lyricLine.id },
                                contentType = { _, _ -> "lyric_line" }
                            ) { index, lyricLine ->
                                val isSynced = lyricLine.timestampMs >= 0L
                                LyricLineRow(
                                    lyricLine = lyricLine,
                                    lineIndex = index,
                                    currentLineIndex = activeLyricIndex,
                                    isSynced = isSynced,
                                    blurEnabled = blurEnabled,
                                    onSeekTo = onSeekTo
                                )
                            }
                        }

                        if (isManualScrolled && activeLyricIndex in lyrics.indices) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable {
                                        coroutineScope.launch {
                                            isManualScrolled = false
                                            if (activeLyricIndex in lyrics.indices) {
                                                listState.animateScrollToItem(
                                                    index = activeLyricIndex,
                                                    scrollOffset = -220
                                                )
                                            }
                                        }
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_sync),
                                        contentDescription = "Sync Lyrics",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Sync",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lyrics Line Row matching Apple Music shallow depth-of-field focus:
 * - Uniform 26sp font size across all lines (no layout shifts!).
 * - Active Line: Sharp (blur = 0), fully opaque (alpha = 1.0) with subtle ambient text glow shadow.
 * - Distant Lines: Gradually blurs and dims based on signed distance (past lines fade faster).
 * - Pre-roll state: alpha = 0.6, blur = 0 for all lines.
 * - Unsynced lyrics: alpha = 1.0, blur = 0 for all lines.
 * - Smooth 400ms FastOutSlowInEasing transitions.
 */
@Composable
private fun LyricLineRow(
    lyricLine: LyricLine,
    lineIndex: Int,
    currentLineIndex: Int,
    isSynced: Boolean,
    blurEnabled: Boolean = true,
    fontSizeSp: Float = 26f,
    onSeekTo: (Long) -> Unit
) {
    val supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val focusState = remember(lineIndex, currentLineIndex, isSynced, blurEnabled, supportsHardwareBlur) {
        AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = lineIndex,
            currentLineIndex = currentLineIndex,
            isSynced = isSynced,
            blurEnabled = blurEnabled,
            isPlatformBlurSupported = supportsHardwareBlur
        )
    }

    val targetBlurDp = focusState.blurEm * fontSizeSp
    val targetAlpha = focusState.alpha

    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "LyricAlpha"
    )
    val animatedBlurDp by animateFloatAsState(
        targetValue = targetBlurDp,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "LyricBlur"
    )

    val isActive = isSynced && currentLineIndex >= 0 && lineIndex == currentLineIndex

    val textShadow = if (isActive && animatedAlpha > 0.8f) {
        Shadow(
            color = Color.White.copy(alpha = 0.55f),
            offset = Offset(0f, 0f),
            blurRadius = 18f
        )
    } else {
        null
    }

    val modifierWithBlur = if (supportsHardwareBlur && animatedBlurDp > 0.1f) {
        Modifier.blur(animatedBlurDp.dp)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = isSynced) { onSeekTo(lyricLine.timestampMs) }
            .then(modifierWithBlur)
            .padding(vertical = 12.dp, horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = lyricLine.text.ifBlank { "•••" },
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (fontSizeSp * 1.35f).sp,
                shadow = textShadow,
                textAlign = TextAlign.Start
            ),
            color = Color.White.copy(alpha = animatedAlpha),
            overflow = TextOverflow.Visible,
            modifier = Modifier.fillMaxWidth()
        )
    }
}