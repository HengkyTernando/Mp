package com.mp.musicplayer.presentation.nowplaying

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.mp.musicplayer.presentation.nowplaying.components.AddToPlaylistBottomSheet
import com.mp.musicplayer.presentation.nowplaying.components.AudioOutputSelectionDialog
import com.mp.musicplayer.presentation.nowplaying.components.BottomGlassPanel
import com.mp.musicplayer.presentation.nowplaying.components.NowPlayingArtwork
import com.mp.musicplayer.presentation.nowplaying.components.NowPlayingDragHandle
import com.mp.musicplayer.presentation.nowplaying.components.NowPlayingOptionsMenuSheet
import com.mp.musicplayer.presentation.nowplaying.components.PlaybackControlsRow
import com.mp.musicplayer.presentation.nowplaying.components.PlaybackProgressSection
import com.mp.musicplayer.presentation.nowplaying.components.SyncedLyricsSheet
import com.mp.musicplayer.presentation.nowplaying.components.TrackInfoRow
import com.mp.musicplayer.presentation.nowplaying.components.VolumeControlRow
import com.mp.musicplayer.presentation.nowplaying.components.resolveOutputDevices
import com.mp.musicplayer.presentation.theme.BackgroundBlack
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.koin.androidx.compose.koinViewModel

@Composable
fun NowPlayingScreen(
    uiState: NowPlayingUiState,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NowPlayingViewModel = koinViewModel()
) {
    val track = uiState.currentTrack
    val context = LocalContext.current
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val dominantColor by rememberDominantColor(albumArtUri = track?.albumArtUri)
    val hazeState = remember { HazeState() }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var showLyricsSheet by remember { mutableStateOf(false) }
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
    var showOptionsMenuSheet by remember { mutableStateOf(false) }
    var showAudioOutputDialog by remember { mutableStateOf(false) }
    var outputDevices by remember { mutableStateOf(resolveOutputDevices(audioManager)) }
    val activeDeviceName = outputDevices.firstOrNull() ?: "Phone Speaker"

    val lyricsPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLyricsFromUri(uri.toString())
        }
    }

    DisposableEffect(audioManager) {
        val deviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                outputDevices = resolveOutputDevices(audioManager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                outputDevices = resolveOutputDevices(audioManager)
            }
        }
        audioManager.registerAudioDeviceCallback(deviceCallback, null)
        onDispose {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
        }
    }

    BackHandler(enabled = showLyricsSheet) {
        showLyricsSheet = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        // Background Layer marked as Haze source so GlassSurface blurs album art & gradient behind it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        ) {
            if (track?.albumArtUri != null) {
                SubcomposeAsyncImage(
                    model = track.albumArtUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(radius = 25.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Black.copy(alpha = 0.70f),
                                    Color.Black.copy(alpha = 0.98f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    dominantColor.copy(alpha = 0.88f),
                                    dominantColor.copy(alpha = 0.40f),
                                    BackgroundBlack
                                )
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NowPlayingDragHandle(onCollapse = onCollapse)

            Spacer(modifier = Modifier.weight(0.4f))

            NowPlayingArtwork(
                track = track,
                onClick = { showLyricsSheet = !showLyricsSheet },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.weight(0.4f))

            TrackInfoRow(
                track = track,
                isFavorite = uiState.isFavorite,
                onToggleFavorite = onToggleFavorite,
                onAddClick = { showAddToPlaylistSheet = true },
                onMenuClick = { showOptionsMenuSheet = true }
            )

            val currentLyricText = remember(uiState.lyrics, uiState.activeLyricIndex) {
                when {
                    uiState.lyrics.isEmpty() -> "No lyrics"
                    uiState.activeLyricIndex in uiState.lyrics.indices -> {
                        uiState.lyrics[uiState.activeLyricIndex].text.trim().ifBlank { "..." }
                    }
                    else -> "..."
                }
            }
            Text(
                text = currentLyricText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLyricsSheet = true }
                    .padding(top = 8.dp, bottom = 12.dp)
            )

            PlaybackProgressSection(
                currentPositionMs = uiState.currentPositionMs,
                durationMs = uiState.durationMs,
                progress = uiState.progress,
                audioSpec = uiState.audioSpec,
                onSeekTo = onSeekTo
            )

            Spacer(modifier = Modifier.height(20.dp))

            PlaybackControlsRow(
                isPlaying = uiState.isPlaying,
                shuffleEnabled = uiState.shuffleEnabled,
                repeatMode = uiState.repeatMode,
                onToggleShuffle = onToggleShuffle,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onCycleRepeat = onCycleRepeat
            )

            Spacer(modifier = Modifier.height(20.dp))

            VolumeControlRow(audioManager = audioManager)

            Spacer(modifier = Modifier.height(20.dp))

            BottomGlassPanel(
                hazeState = hazeState,
                showLyricsSheet = showLyricsSheet,
                deviceName = activeDeviceName,
                onAudioOutputClick = { showAudioOutputDialog = true },
                onLyricsToggle = { showLyricsSheet = !showLyricsSheet }
            )
        }

        AnimatedVisibility(
            visible = showLyricsSheet,
            enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut()
        ) {
            SyncedLyricsSheet(
                lyrics = uiState.lyrics,
                activeLyricIndex = uiState.activeLyricIndex,
                trackTitle = track?.title ?: "",
                trackArtist = track?.artist ?: "",
                isFetchingLyrics = uiState.isFetchingLyrics,
                lyricsError = uiState.lyricsError,
                onClose = { showLyricsSheet = false },
                onSearchOnlineLyrics = viewModel::fetchLyricsFromApi,
                onImportLyrics = { lyricsPickerLauncher.launch(arrayOf("*/*")) },
                onSeekTo = onSeekTo
            )
        }

        if (showAddToPlaylistSheet) {
            AddToPlaylistBottomSheet(
                playlists = userPlaylists,
                onSelectPlaylist = { playlistId ->
                    viewModel.addCurrentTrackToPlaylist(playlistId)
                    showAddToPlaylistSheet = false
                },
                onDismiss = { showAddToPlaylistSheet = false }
            )
        }

        if (showOptionsMenuSheet) {
            NowPlayingOptionsMenuSheet(
                track = track,
                isFavorite = uiState.isFavorite,
                onToggleFavorite = {
                    onToggleFavorite()
                    showOptionsMenuSheet = false
                },
                onOpenAddToPlaylist = {
                    showOptionsMenuSheet = false
                    showAddToPlaylistSheet = true
                },
                onOpenLyrics = {
                    showOptionsMenuSheet = false
                    showLyricsSheet = true
                },
                onDismiss = { showOptionsMenuSheet = false }
            )
        }

        if (showAudioOutputDialog) {
            AudioOutputSelectionDialog(
                devices = outputDevices,
                currentDevice = activeDeviceName,
                onOpenSystemOutputSettings = {
                    showAudioOutputDialog = false
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Intent(Settings.Panel.ACTION_VOLUME)
                    } else {
                        Intent(Settings.ACTION_SOUND_SETTINGS)
                    }
                    runCatching { context.startActivity(intent) }
                },
                onDismiss = { showAudioOutputDialog = false }
            )
        }
    }
}
