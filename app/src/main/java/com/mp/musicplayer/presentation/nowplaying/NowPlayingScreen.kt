package com.mp.musicplayer.presentation.nowplaying

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.PlaybackProgress
import com.mp.musicplayer.domain.model.formatArtists
import com.mp.musicplayer.presentation.components.TrackArtworkImage
import com.mp.musicplayer.presentation.nowplaying.components.AddToPlaylistBottomSheet
import com.mp.musicplayer.presentation.nowplaying.components.AudioOutputBottomSheet
import com.mp.musicplayer.presentation.nowplaying.components.BottomGlassPanel
import com.mp.musicplayer.presentation.nowplaying.components.NowPlayingArtwork
import com.mp.musicplayer.presentation.nowplaying.components.NowPlayingDragHandle
import com.mp.musicplayer.presentation.nowplaying.components.NowPlayingOptionsMenuSheet
import com.mp.musicplayer.presentation.nowplaying.components.PlaybackControlsRow
import com.mp.musicplayer.presentation.nowplaying.components.PlaybackProgressSection
import com.mp.musicplayer.presentation.nowplaying.components.SyncedLyricsSheet
import com.mp.musicplayer.presentation.nowplaying.components.TrackInfoRow
import com.mp.musicplayer.presentation.nowplaying.components.VolumeControlRow
import com.mp.musicplayer.presentation.nowplaying.components.openSystemMediaOutputPanel
import com.mp.musicplayer.presentation.nowplaying.components.resolveOutputDevices
import com.mp.musicplayer.presentation.nowplaying.components.switchAudioOutputRoute
import com.mp.musicplayer.presentation.theme.BackgroundBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel

@Composable
fun NowPlayingScreen(
    uiState: NowPlayingUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    activeLyricIndexFlow: StateFlow<Int>,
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
    val coroutineScope = rememberCoroutineScope()

    val useBlurredArtBackground =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && track?.albumArtUri != null
    // Skip Palette extraction when single-pass hardware artwork blur is active.
    val dominantColor by rememberDominantColor(
        albumArtUri = if (useBlurredArtBackground) null else track?.albumArtUri
    )

    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var showLyricsSheet by remember { mutableStateOf(false) }
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
    var showOptionsMenuSheet by remember { mutableStateOf(false) }
    var showAudioOutputDialog by remember { mutableStateOf(false) }
    var userSelectedDevice by remember { mutableStateOf<String?>(null) }
    var outputDevices by remember { mutableStateOf(listOf("Phone Speaker")) }

    val activeDeviceName = remember(userSelectedDevice, outputDevices) {
        if (userSelectedDevice != null && userSelectedDevice in outputDevices) {
            userSelectedDevice!!
        } else {
            outputDevices.firstOrNull() ?: "Phone Speaker"
        }
    }

    val lyricsPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLyricsFromUri(uri.toString())
        }
    }

    LaunchedEffect(audioManager, showAudioOutputDialog) {
        outputDevices = withContext(Dispatchers.IO) {
            resolveOutputDevices(audioManager)
        }
    }

    DisposableEffect(context, audioManager) {
        val updateDevices = {
            coroutineScope.launch(Dispatchers.IO) {
                val updated = resolveOutputDevices(audioManager)
                withContext(Dispatchers.Main) {
                    outputDevices = updated
                }
            }
        }

        val deviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                updateDevices()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                updateDevices()
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                updateDevices()
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            addAction(Intent.ACTION_HEADSET_PLUG)
        }

        audioManager.registerAudioDeviceCallback(deviceCallback, null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }

        onDispose {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
            runCatching { context.unregisterReceiver(receiver) }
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
        NowPlayingBackground(
            albumArtUri = track?.albumArtUri,
            useBlurredArtBackground = useBlurredArtBackground,
            dominantColor = dominantColor
        )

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
                onClick = remember { { showLyricsSheet = !showLyricsSheet } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.weight(0.4f))

            TrackInfoRow(
                track = track,
                isFavorite = uiState.isFavorite,
                onToggleFavorite = onToggleFavorite,
                onAddClick = remember { { showAddToPlaylistSheet = true } },
                onMenuClick = remember { { showOptionsMenuSheet = true } }
            )

            CurrentLyricLinePreview(
                lyrics = uiState.lyrics,
                activeLyricIndexFlow = activeLyricIndexFlow,
                onClick = remember { { showLyricsSheet = true } }
            )

            PlaybackProgressSection(
                progressFlow = progressFlow,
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
                showLyricsSheet = showLyricsSheet,
                deviceName = activeDeviceName,
                onAudioOutputClick = remember { { showAudioOutputDialog = true } },
                onLyricsToggle = remember { { showLyricsSheet = !showLyricsSheet } }
            )
        }

        AnimatedVisibility(
            visible = showLyricsSheet,
            enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
            exit = fadeOut()
        ) {
            SyncedLyricsSheet(
                lyrics = uiState.lyrics,
                activeLyricIndexFlow = activeLyricIndexFlow,
                trackTitle = track?.title ?: "",
                trackArtist = track?.artist.formatArtists("Unknown Artist"),
                albumArtUri = track?.albumArtUri,
                isFavorite = uiState.isFavorite,
                isFetchingLyrics = uiState.isFetchingLyrics,
                lyricsError = uiState.lyricsError,
                onClose = remember { { showLyricsSheet = false } },
                onSearchOnlineLyrics = viewModel::fetchLyricsFromApi,
                onImportLyrics = { lyricsPickerLauncher.launch(arrayOf("*/*")) },
                onSeekTo = onSeekTo,
                onToggleFavorite = onToggleFavorite,
                onAddToPlaylist = { showAddToPlaylistSheet = true },
                onShowOptions = { showOptionsMenuSheet = true }
            )
        }

        if (showAddToPlaylistSheet) {
            val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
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
            AudioOutputBottomSheet(
                devices = outputDevices,
                currentDevice = activeDeviceName,
                onSelectDevice = { selectedDevice: String ->
                    userSelectedDevice = selectedDevice
                    switchAudioOutputRoute(context, audioManager, selectedDevice)
                },
                onOpenSystemOutputSettings = {
                    openSystemMediaOutputPanel(context)
                },
                onDismiss = { showAudioOutputDialog = false }
            )
        }
    }
}

@Composable
private fun NowPlayingBackground(
    albumArtUri: String?,
    useBlurredArtBackground: Boolean,
    dominantColor: Color
) {
    val artScrimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.30f),
                Color.Black.copy(alpha = 0.70f),
                Color.Black.copy(alpha = 0.98f)
            )
        )
    }

    if (useBlurredArtBackground && albumArtUri != null) {
        // Single-pass downsampled blur cached in an offscreen compositing layer.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            TrackArtworkImage(
                albumArtUri = albumArtUri,
                contentDescription = null,
                targetSizePx = 160,
                crossfade = true,
                useRgb565 = true,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(radius = 20.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(artScrimBrush)
            )
        }
    } else {
        val gradientBrush = remember(dominantColor) {
            Brush.verticalGradient(
                colors = listOf(
                    dominantColor.copy(alpha = 0.88f),
                    dominantColor.copy(alpha = 0.40f),
                    BackgroundBlack
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBrush)
        )
    }
}

@Composable
private fun CurrentLyricLinePreview(
    lyrics: List<LyricLine>,
    activeLyricIndexFlow: StateFlow<Int>,
    onClick: () -> Unit
) {
    val activeLyricIndex by activeLyricIndexFlow.collectAsStateWithLifecycle()
    val currentLyricText = remember(lyrics, activeLyricIndex) {
        when {
            lyrics.isEmpty() -> "No lyrics"
            activeLyricIndex in lyrics.indices -> {
                lyrics[activeLyricIndex].text.trim().ifBlank { "..." }
            }
            else -> "..."
        }
    }

    AnimatedContent(
        targetState = currentLyricText,
        transitionSpec = {
            (slideInVertically(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { height -> height / 2 }
            ) + fadeIn(animationSpec = tween(220)))
                .togetherWith(
                    slideOutVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        targetOffsetY = { height -> -height / 2 }
                    ) + fadeOut(animationSpec = tween(180))
                )
        },
        label = "LyricPreviewTextAnimation",
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 8.dp, bottom = 12.dp)
    ) { lyricText ->
        Text(
            text = lyricText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                shadow = Shadow(
                    color = Color.White.copy(alpha = 0.40f),
                    offset = Offset(0f, 0f),
                    blurRadius = 12f
                )
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
