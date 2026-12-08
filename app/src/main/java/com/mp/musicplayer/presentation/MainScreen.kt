package com.mp.musicplayer.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mp.musicplayer.presentation.album.AlbumDetailScreen
import com.mp.musicplayer.presentation.artist.ArtistDetailScreen
import com.mp.musicplayer.presentation.components.GlassSurface
import com.mp.musicplayer.presentation.components.MiniPlayer
import com.mp.musicplayer.presentation.favorites.FavoritesScreen
import com.mp.musicplayer.presentation.home.HomeScreen
import com.mp.musicplayer.presentation.library.LibraryScreen
import com.mp.musicplayer.presentation.mix.MixDetailScreen
import com.mp.musicplayer.presentation.mix.MixScreen
import com.mp.musicplayer.presentation.navigation.AppRoute
import com.mp.musicplayer.presentation.navigation.BottomNavDestination
import com.mp.musicplayer.presentation.nowplaying.NowPlayingScreen
import com.mp.musicplayer.presentation.nowplaying.NowPlayingViewModel
import com.mp.musicplayer.presentation.search.SearchScreen
import com.mp.musicplayer.presentation.theme.ActiveCyan
import com.mp.musicplayer.presentation.theme.BackgroundBlack
import com.mp.musicplayer.presentation.theme.TextPrimary
import com.mp.musicplayer.presentation.theme.TextSecondary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    nowPlayingViewModel: NowPlayingViewModel = koinViewModel()
) {
    val hazeState = remember { HazeState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val nowPlayingState by nowPlayingViewModel.uiState.collectAsStateWithLifecycle()
    val activeTrack = nowPlayingState.currentTrack

    var isNowPlayingExpanded by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val progressX = (dragOffsetX / screenWidthPx).coerceIn(0f, 1f)
    val progressY = (dragOffsetY / screenHeightPx).coerceIn(0f, 1f)
    val totalProgress = (progressX + progressY).coerceIn(0f, 1f)

    val overlayScale = 1.0f - (totalProgress * 0.10f)
    val overlayAlpha = 1.0f - (totalProgress * 0.50f)
    val overlayCornerRadiusDp = 28.dp * totalProgress
    val underlayScale = 0.95f + (totalProgress * 0.05f)

    BackHandler(enabled = isNowPlayingExpanded) {
        coroutineScope.launch {
            animate(
                initialValue = dragOffsetY,
                targetValue = screenHeightPx,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) { value, _ -> dragOffsetY = value }
            isNowPlayingExpanded = false
            dragOffsetX = 0f
            dragOffsetY = 0f
        }
    }

    val activeDestination = when (currentRoute) {
        AppRoute.MIX, AppRoute.PLAYLIST_DETAIL -> BottomNavDestination.MIX
        AppRoute.LIBRARY, AppRoute.ALBUM_DETAIL, AppRoute.ARTIST_DETAIL -> BottomNavDestination.LIBRARY
        else -> BottomNavDestination.HOME
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        // Base navigation host with depth scaling during drag
        NavHost(
            navController = navController,
            startDestination = AppRoute.HOME,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isNowPlayingExpanded) {
                        scaleX = underlayScale
                        scaleY = underlayScale
                    } else {
                        scaleX = 1f
                        scaleY = 1f
                    }
                }
                .hazeSource(state = hazeState)
        ) {
            composable(AppRoute.HOME) {
                HomeScreen(
                    onTrackClick = { track, queue ->
                        val startIndex = queue.indexOfFirst { it.id == track.id }
                            .takeIf { it >= 0 } ?: 0
                        nowPlayingViewModel.playTracks(
                            tracks = queue,
                            startIndex = startIndex
                        )
                        isNowPlayingExpanded = true
                    },
                    onAlbumClick = { albumId ->
                        navController.navigate(AppRoute.albumDetail(albumId))
                    },
                    onFavoritesClick = {
                        navController.navigate(AppRoute.FAVORITES)
                    }
                )
            }

            composable(AppRoute.MIX) {
                MixScreen(
                    onMixClick = { playlistId ->
                        navController.navigate(AppRoute.playlistDetail(playlistId))
                    }
                )
            }

            composable(AppRoute.LIBRARY) {
                LibraryScreen(
                    onTrackClick = { track, queue ->
                        val startIndex = queue.indexOfFirst { it.id == track.id }
                            .takeIf { it >= 0 } ?: 0
                        nowPlayingViewModel.playTracks(
                            tracks = queue,
                            startIndex = startIndex
                        )
                        isNowPlayingExpanded = true
                    },
                    onAlbumClick = { albumId ->
                        navController.navigate(AppRoute.albumDetail(albumId))
                    },
                    onArtistClick = { artistName ->
                        navController.navigate(AppRoute.artistDetail(artistName))
                    },
                    onPlaylistClick = { playlistId ->
                        navController.navigate(AppRoute.playlistDetail(playlistId))
                    },
                    onFavoritesClick = {
                        navController.navigate(AppRoute.FAVORITES)
                    }
                )
            }

            composable(AppRoute.FAVORITES) {
                FavoritesScreen(
                    onTrackClick = { track, queue ->
                        val startIndex = queue.indexOfFirst { it.id == track.id }
                            .takeIf { it >= 0 } ?: 0
                        nowPlayingViewModel.playTracks(
                            tracks = queue,
                            startIndex = startIndex
                        )
                        isNowPlayingExpanded = true
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = AppRoute.PLAYLIST_DETAIL,
                arguments = listOf(
                    navArgument(AppRoute.ARG_PLAYLIST_ID) { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val playlistId = backStackEntry.arguments?.getLong(AppRoute.ARG_PLAYLIST_ID) ?: 0L
                MixDetailScreen(
                    playlistId = playlistId,
                    onBackClick = { navController.popBackStack() },
                    onPlayMix = { tracks, startIndex ->
                        nowPlayingViewModel.playTracks(
                            tracks = tracks,
                            startIndex = startIndex
                        )
                        isNowPlayingExpanded = true
                    }
                )
            }

            composable(AppRoute.SEARCH) {
                SearchScreen(
                    onTrackClick = { track, results ->
                        val startIndex = results.indexOfFirst { it.id == track.id }
                            .takeIf { it >= 0 } ?: 0
                        nowPlayingViewModel.playTracks(
                            tracks = results,
                            startIndex = startIndex
                        )
                        isNowPlayingExpanded = true
                    }
                )
            }

            composable(
                route = AppRoute.ALBUM_DETAIL,
                arguments = listOf(
                    navArgument(AppRoute.ARG_ALBUM_ID) { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val albumId = backStackEntry.arguments?.getLong(AppRoute.ARG_ALBUM_ID) ?: 0L
                AlbumDetailScreen(
                    albumId = albumId,
                    currentTrackId = nowPlayingState.currentTrack?.id,
                    onBackClick = { navController.popBackStack() },
                    onPlayAlbum = { tracks, startIndex, shuffle ->
                        nowPlayingViewModel.playTracks(
                            tracks = tracks,
                            startIndex = startIndex,
                            shuffle = shuffle
                        )
                        isNowPlayingExpanded = true
                    }
                )
            }

            composable(
                route = AppRoute.ARTIST_DETAIL,
                arguments = listOf(
                    navArgument(AppRoute.ARG_ARTIST_NAME) { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val encodedName = backStackEntry.arguments?.getString(AppRoute.ARG_ARTIST_NAME) ?: ""
                val artistName = android.net.Uri.decode(encodedName)
                ArtistDetailScreen(
                    artistName = artistName,
                    currentTrackId = nowPlayingState.currentTrack?.id,
                    onBackClick = { navController.popBackStack() },
                    onPlayArtist = { tracks, startIndex, shuffle ->
                        nowPlayingViewModel.playTracks(
                            tracks = tracks,
                            startIndex = startIndex,
                            shuffle = shuffle
                        )
                        isNowPlayingExpanded = true
                    }
                )
            }
        }

        // Floating Mini Player + Glass Bottom Navigation Row
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = activeTrack != null && !isNowPlayingExpanded,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                if (activeTrack != null) {
                    MiniPlayer(
                        track = activeTrack,
                        isPlaying = nowPlayingState.isPlaying,
                        progress = nowPlayingState.progress,
                        hazeState = hazeState,
                        onClick = { isNowPlayingExpanded = true },
                        onTogglePlayPause = nowPlayingViewModel::togglePlayPause,
                        onNext = nowPlayingViewModel::skipToNext
                    )
                }
            }

            AnimatedVisibility(
                visible = currentRoute != AppRoute.SEARCH && !isNowPlayingExpanded,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it }
            ) {
                GlassBottomNavigationBar(
                    selectedDestination = activeDestination,
                    onDestinationSelected = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSearchClick = {
                        navController.navigate(AppRoute.SEARCH) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    hazeState = hazeState
                )
            }
        }

        // Full-screen Now Playing Overlay with Dual-Direction (Horizontal & Vertical) Drag-to-Dismiss
        if (activeTrack != null && isNowPlayingExpanded) {
            val cardShape = RoundedCornerShape(overlayCornerRadiusDp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = dragOffsetX
                        translationY = dragOffsetY
                        scaleX = overlayScale
                        scaleY = overlayScale
                        alpha = overlayAlpha
                        clip = overlayCornerRadiusDp.value > 0f
                        shape = cardShape
                        shadowElevation = if (totalProgress > 0.01f) 32.dp.toPx() else 0f
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                coroutineScope.launch {
                                    val thresholdX = screenWidthPx * 0.30f
                                    val thresholdY = screenHeightPx * 0.30f

                                    if (dragOffsetX > thresholdX) {
                                        animate(
                                            initialValue = dragOffsetX,
                                            targetValue = screenWidthPx,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        ) { value, _ -> dragOffsetX = value }
                                        isNowPlayingExpanded = false
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    } else if (dragOffsetY > thresholdY) {
                                        animate(
                                            initialValue = dragOffsetY,
                                            targetValue = screenHeightPx,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        ) { value, _ -> dragOffsetY = value }
                                        isNowPlayingExpanded = false
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    } else {
                                        launch {
                                            animate(
                                                initialValue = dragOffsetX,
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    stiffness = Spring.StiffnessMediumLow,
                                                    dampingRatio = Spring.DampingRatioLowBouncy
                                                )
                                            ) { value, _ -> dragOffsetX = value }
                                        }
                                        launch {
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
                                }
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    launch {
                                        animate(
                                            initialValue = dragOffsetX,
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                stiffness = Spring.StiffnessMediumLow,
                                                dampingRatio = Spring.DampingRatioLowBouncy
                                            )
                                        ) { value, _ -> dragOffsetX = value }
                                    }
                                    launch {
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
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val newX = (dragOffsetX + dragAmount.x).coerceAtLeast(0f)
                                val newY = (dragOffsetY + dragAmount.y).coerceAtLeast(0f)
                                dragOffsetX = newX
                                dragOffsetY = newY
                            }
                        )
                    }
            ) {
                NowPlayingScreen(
                    uiState = nowPlayingState,
                    onCollapse = {
                        coroutineScope.launch {
                            animate(
                                initialValue = dragOffsetY,
                                targetValue = screenHeightPx,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ) { value, _ -> dragOffsetY = value }
                            isNowPlayingExpanded = false
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        }
                    },
                    onTogglePlayPause = nowPlayingViewModel::togglePlayPause,
                    onPrevious = nowPlayingViewModel::skipToPrevious,
                    onNext = nowPlayingViewModel::skipToNext,
                    onSeekTo = nowPlayingViewModel::seekTo,
                    onToggleShuffle = nowPlayingViewModel::toggleShuffle,
                    onCycleRepeat = nowPlayingViewModel::cycleRepeatMode,
                    onToggleFavorite = nowPlayingViewModel::toggleFavorite
                )
            }
        }
    }
}

@Composable
private fun GlassBottomNavigationBar(
    selectedDestination: BottomNavDestination,
    onDestinationSelected: (BottomNavDestination) -> Unit,
    onSearchClick: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Item 1 (Kiri): Kapsul Navigasi Utama (Home, Mix, Library)
        GlassSurface(
            hazeState = hazeState,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavDestination.entries.forEach { destination ->
                    val selected = destination == selectedDestination
                    val itemColor = if (selected) ActiveCyan else TextSecondary

                    val selectedBgModifier = if (selected) {
                        Modifier.background(Color.White.copy(alpha = 0.12f), shape = CircleShape)
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .then(selectedBgModifier)
                            .clickable { onDestinationSelected(destination) }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                                tint = itemColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = destination.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = itemColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Item 2 (Kanan): Tombol Search Bulat Kaca (Glassmorphism Circle)
        GlassSurface(
            hazeState = hazeState,
            shape = CircleShape,
            modifier = Modifier.size(64.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
