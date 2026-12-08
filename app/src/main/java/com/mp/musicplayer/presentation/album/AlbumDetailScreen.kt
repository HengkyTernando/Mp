package com.mp.musicplayer.presentation.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mp.musicplayer.R
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.presentation.components.SwipeBackContainer
import com.mp.musicplayer.presentation.components.TrackArtworkImage
import com.mp.musicplayer.presentation.components.formatTrackDuration
import com.mp.musicplayer.presentation.nowplaying.rememberDominantColor
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AlbumDetailScreen(
    albumId: Long,
    currentTrackId: Long?,
    onBackClick: () -> Unit,
    onPlayAlbum: (tracks: List<Track>, startIndex: Int, shuffle: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    backgroundContent: (@Composable () -> Unit)? = null,
    onTrackOptionClick: (Track) -> Unit = {},
    viewModel: AlbumDetailViewModel = koinViewModel(parameters = { parametersOf(albumId) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val albumArtUri = (uiState as? AlbumDetailUiState.Success)?.albumArtUri

    SwipeBackContainer(
        onBackClick = onBackClick,
        modifier = modifier,
        backgroundContent = backgroundContent
    ) { triggerBack ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            DynamicAlbumBackground(albumArtUri = albumArtUri)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top Bar with Chevron-Left Back Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = triggerBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                when (val state = uiState) {
                    AlbumDetailUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    AlbumDetailUiState.Empty -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "This album has no local tracks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is AlbumDetailUiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 176.dp)
                        ) {
                            item(
                                key = "album_header",
                                contentType = "header"
                            ) {
                                AlbumHeaderSection(
                                    albumTitle = state.albumTitle,
                                    artistName = state.artistName,
                                    albumArtUri = state.albumArtUri,
                                    onPlayClick = { onPlayAlbum(state.tracks, 0, false) },
                                    onShuffleClick = {
                                        val randomIndex = state.tracks.indices.random()
                                        onPlayAlbum(state.tracks, randomIndex, true)
                                    }
                                )
                            }

                            itemsIndexed(
                                items = state.tracks,
                                key = { _, track -> track.id },
                                contentType = { _, _ -> "track" }
                            ) { index, track ->
                                AlbumTrackRow(
                                    trackNumber = if (track.trackNumber > 0) track.trackNumber else index + 1,
                                    track = track,
                                    isCurrentTrack = track.id == currentTrackId,
                                    onClick = { onPlayAlbum(state.tracks, index, false) },
                                    onOptionClick = { onTrackOptionClick(track) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicAlbumBackground(albumArtUri: String?) {
    val dominantColor by rememberDominantColor(albumArtUri = albumArtUri)
    val fallbackBackground = MaterialTheme.colorScheme.background
    val topGradient = remember(dominantColor, fallbackBackground) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to dominantColor.copy(alpha = 0.40f),
                0.42f to fallbackBackground,
                1.0f to fallbackBackground
            )
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(topGradient)
    )
}

@Composable
private fun AlbumHeaderSection(
    albumTitle: String,
    artistName: String,
    albumArtUri: String?,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val coverShape = RoundedCornerShape(16.dp)
        TrackArtworkImage(
            albumArtUri = albumArtUri,
            contentDescription = albumTitle,
            targetSizePx = 600,
            fallbackIconRes = R.drawable.ic_album,
            fallbackIconSize = 64.dp,
            crossfade = true,
            modifier = Modifier
                .size(220.dp)
                .shadow(elevation = 16.dp, shape = coverShape, clip = false)
                .clip(coverShape)
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = albumTitle,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = artistName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onPlayClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_arrow),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Play",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onShuffleClick),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shuffle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Shuffle",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun AlbumTrackRow(
    trackNumber: Int,
    track: Track,
    isCurrentTrack: Boolean,
    onClick: () -> Unit,
    onOptionClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(30.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isCurrentTrack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_graphic_eq),
                        contentDescription = "Playing",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = trackNumber.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = formatTrackDuration(track.duration),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )

            IconButton(
                onClick = onOptionClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert),
                    contentDescription = "Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(start = 58.dp, end = 20.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
        )
    }
}
