package com.mp.musicplayer.presentation.artist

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
fun ArtistDetailScreen(
    artistName: String,
    currentTrackId: Long?,
    onBackClick: () -> Unit,
    onPlayArtist: (tracks: List<Track>, startIndex: Int, shuffle: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    backgroundContent: (@Composable () -> Unit)? = null,
    onTrackOptionClick: (Track) -> Unit = {},
    viewModel: ArtistDetailViewModel = koinViewModel(parameters = { parametersOf(artistName) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val albumArtUri = (uiState as? ArtistDetailUiState.Success)?.albumArtUri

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
            DynamicArtistBackground(albumArtUri = albumArtUri)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = triggerBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = "ARTIST",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }

                when (val state = uiState) {
                    ArtistDetailUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    ArtistDetailUiState.Empty -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tracks found for this artist.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is ArtistDetailUiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 176.dp)
                        ) {
                            item(
                                key = "artist_header",
                                contentType = "header"
                            ) {
                                ArtistHeaderSection(
                                    artistName = state.artistName,
                                    trackCount = state.tracks.size,
                                    albumArtUri = state.albumArtUri,
                                    onPlayClick = { onPlayArtist(state.tracks, 0, false) },
                                    onShuffleClick = {
                                        val randomIndex = state.tracks.indices.random()
                                        onPlayArtist(state.tracks, randomIndex, true)
                                    }
                                )
                            }

                            itemsIndexed(
                                items = state.tracks,
                                key = { _, track -> track.id },
                                contentType = { _, _ -> "track" }
                            ) { index, track ->
                                ArtistTrackRow(
                                    trackNumber = index + 1,
                                    track = track,
                                    isCurrentTrack = track.id == currentTrackId,
                                    onClick = { onPlayArtist(state.tracks, index, false) },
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
private fun DynamicArtistBackground(albumArtUri: String?) {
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
private fun ArtistHeaderSection(
    artistName: String,
    trackCount: Int,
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
        val coverShape = CircleShape
        TrackArtworkImage(
            albumArtUri = albumArtUri,
            contentDescription = artistName,
            targetSizePx = 560,
            fallbackIconRes = R.drawable.ic_person,
            fallbackIconSize = 72.dp,
            crossfade = true,
            modifier = Modifier
                .size(200.dp)
                .shadow(elevation = 16.dp, shape = coverShape, clip = false)
                .clip(coverShape)
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = artistName,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "$trackCount Tracks",
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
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
private fun ArtistTrackRow(
    trackNumber: Int,
    track: Track,
    isCurrentTrack: Boolean,
    onClick: () -> Unit,
    onOptionClick: () -> Unit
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

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrentTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.album,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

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
