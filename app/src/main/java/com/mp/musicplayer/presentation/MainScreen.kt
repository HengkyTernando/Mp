package com.mp.musicplayer.presentation

import android.os.Build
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.ui.res.painterResource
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
import com.mp.musicplayer.R
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.presentation.album.AlbumDetailScreen
import com.mp.musicplayer.presentation.artist.ArtistDetailScreen
import com.mp.musicplayer.presentation.browse.BrowseScreen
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
import com.mp.musicplayer.presentation.nowplaying.components.AddToPlaylistBottomSheet
import com.mp.musicplayer.presentation.nowplaying.components.SongOptionsMenuSheet
import com.mp.musicplayer.presentation.search.SearchScreen
import com.mp.musicplayer.presentation.theme.BackgroundBlack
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
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    val onTrackOptionClick: (Track) -> Unit = remember { { track -> optionsTrack = track } }

    val showOverlay = isNowPlayingExpanded && activeTrack != null
    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = remember(density, configuration.screenHeightDp) {
        with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    }

    // Drag offset is read strictly inside graphicsLayer lambdas to avoid per-frame recomposition.
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val overlayShape = remember { RoundedCornerShape(28.dp) }

    LaunchedEffect(activeTrack) {
        if (activeTrack == null) {
            isNowPlayingExpanded = false
            dragOffsetY = 0f
        }
    }

    val collapseOverlay: () -> Unit = remember(coroutineScope, screenHeightPx) {
        {
            coroutineScope.launch {
                animate(
                    initialValue = dragOffsetY,
                    targetValue = screenHeightPx,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) { value, _ -> dragOffsetY = value }
                isNowPlayingExpanded = false
            }
        }
    }

    val expandOverlay: () -> Unit = remember {
        {
            dragOffsetY = 0f
            isNowPlayingExpanded = true
        }
    }

    val playFromTrackQueue: (Track, List<Track>) -> Unit = remember(nowPlayingViewModel) {
        { track, queue ->
            val startIndex = queue.indexOfFirst { it.id == track.id }
                .takeIf { it >= 0 } ?: 0
            nowPlayingViewModel.playTracks(
                tracks = queue,
                startIndex = startIndex
            )
            dragOffsetY = 0f
            isNowPlayingExpanded = true
        }
    }

    val navigateBack: () -> Unit = remember(navController) {
        {
            navController.popBackStack()
            Unit
        }
    }

    val activeDestination = when (currentRoute) {
        AppRoute.MIX, AppRoute.PLAYLIST_DETAIL -> BottomNavDestination.MIX
        AppRoute.LIBRARY, AppRoute.ALBUM_DETAIL, AppRoute.ARTIST_DETAIL -> BottomNavDestination.LIBRARY
        else -> BottomNavDestination.HOME
    }

    val useHazeSource = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !showOverlay

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        val navHostBaseModifier = Modifier
            .fillMaxSize()
            .background(BackgroundBlack)
            .graphicsLayer {
                if (showOverlay) {
                    val totalProgress = (dragOffsetY / screenHeightPx).coerceIn(0f, 1f)
                    val underlayScale = 0.95f + (totalProgress * 0.05f)
                    scaleX = underlayScale
                    scaleY = underlayScale
                    // Skip drawing the occluded NavHost when Now Playing covers 100% of the screen.
                    alpha = if (totalProgress <= 0.001f) 0f else 1f
                } else {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = 1f
                }
            }

        val navHostModifier = if (useHazeSource) {
            navHostBaseModifier.hazeSource(state = hazeState)
        } else {
            navHostBaseModifier
        }

        val previousBackStackEntry = navController.previousBackStackEntry

        val backgroundTabContent: (@Composable () -> Unit)? = if (previousBackStackEntry != null) {
            {
                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides previousBackStackEntry,
                    LocalLifecycleOwner provides previousBackStackEntry
                ) {
                    when (activeDestination) {
                        BottomNavDestination.HOME -> {
                            HomeScreen(
                                onTrackClick = playFromTrackQueue,
                                onAlbumClick = remember(navController) {
                                    { albumId -> navController.navigate(AppRoute.albumDetail(albumId)) }
                                },
                                onFavoritesClick = remember(navController) {
                                    { navController.navigate(AppRoute.FAVORITES) }
                                },
                                onTrackOptionClick = onTrackOptionClick
                            )
                        }
                        BottomNavDestination.MIX -> {
                            MixScreen(
                                onMixClick = remember(navController) {
                                    { playlistId -> navController.navigate(AppRoute.playlistDetail(playlistId)) }
                                }
                            )
                        }
                        BottomNavDestination.LIBRARY -> {
                            LibraryScreen(
                                onTrackClick = playFromTrackQueue,
                                onAlbumClick = remember(navController) {
                                    { albumId -> navController.navigate(AppRoute.albumDetail(albumId)) }
                                },
                                onArtistClick = remember(navController) {
                                    { artistName -> navController.navigate(AppRoute.artistDetail(artistName)) }
                                },
                                onPlaylistClick = remember(navController) {
                                    { playlistId -> navController.navigate(AppRoute.playlistDetail(playlistId)) }
                                },
                                onFavoritesClick = remember(navController) {
                                    { navController.navigate(AppRoute.FAVORITES) }
                                },
                                onTrackOptionClick = onTrackOptionClick
                            )
                        }
                    }
                }
            }
        } else null

        // Base navigation host with depth scaling during drag
        NavHost(
            navController = navController,
            startDestination = AppRoute.HOME,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            modifier = navHostModifier
        ) {
            composable(AppRoute.HOME) {
                HomeScreen(
                    onTrackClick = playFromTrackQueue,
                    onAlbumClick = remember(navController) {
                        { albumId -> navController.navigate(AppRoute.albumDetail(albumId)) }
                    },
                    onFavoritesClick = remember(navController) {
                        { navController.navigate(AppRoute.FAVORITES) }
                    },
                    onTrackOptionClick = onTrackOptionClick
                )
            }

            composable(AppRoute.MIX) {
                MixScreen(
                    onMixClick = remember(navController) {
                        { playlistId -> navController.navigate(AppRoute.playlistDetail(playlistId)) }
                    }
                )
            }

            composable(AppRoute.LIBRARY) {
                LibraryScreen(
                    onTrackClick = playFromTrackQueue,
                    onAlbumClick = remember(navController) {
                        { albumId -> navController.navigate(AppRoute.albumDetail(albumId)) }
                    },
                    onArtistClick = remember(navController) {
                        { artistName -> navController.navigate(AppRoute.artistDetail(artistName)) }
                    },
                    onPlaylistClick = remember(navController) {
                        { playlistId -> navController.navigate(AppRoute.playlistDetail(playlistId)) }
                    },
                    onFavoritesClick = remember(navController) {
                        { navController.navigate(AppRoute.FAVORITES) }
                    },
                    onTrackOptionClick = onTrackOptionClick
                )
            }

            composable(AppRoute.FAVORITES) {
                FavoritesScreen(
                    onTrackClick = playFromTrackQueue,
                    onBackClick = navigateBack,
                    backgroundContent = backgroundTabContent,
                    onTrackOptionClick = onTrackOptionClick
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
                    onBackClick = navigateBack,
                    backgroundContent = backgroundTabContent,
                    onPlayMix = remember(nowPlayingViewModel) {
                        { tracks, startIndex ->
                            nowPlayingViewModel.playTracks(
                                tracks = tracks,
                                startIndex = startIndex
                            )
                            isNowPlayingExpanded = true
                        }
                    },
                    onTrackOptionClick = onTrackOptionClick
                )
            }

            composable(AppRoute.SEARCH) {
                SearchScreen(
                    onTrackClick = playFromTrackQueue,
                    onTrackOptionClick = onTrackOptionClick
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
                    onBackClick = navigateBack,
                    backgroundContent = backgroundTabContent,
                    onPlayAlbum = remember(nowPlayingViewModel) {
                        { tracks, startIndex, shuffle ->
                            nowPlayingViewModel.playTracks(
                                tracks = tracks,
                                startIndex = startIndex,
                                shuffle = shuffle
                            )
                            isNowPlayingExpanded = true
                        }
                    },
                    onTrackOptionClick = onTrackOptionClick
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
                    onBackClick = navigateBack,
                    backgroundContent = backgroundTabContent,
                    onPlayArtist = remember(nowPlayingViewModel) {
                        { tracks, startIndex, shuffle ->
                            nowPlayingViewModel.playTracks(
                                tracks = tracks,
                                startIndex = startIndex,
                                shuffle = shuffle
                            )
                            isNowPlayingExpanded = true
                        }
                    },
                    onTrackOptionClick = onTrackOptionClick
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
                visible = false,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                if (activeTrack != null) {
                    MiniPlayer(
                        track = activeTrack,
                        isPlaying = nowPlayingState.isPlaying,
                        progressFlow = nowPlayingViewModel.playbackProgress,
                        hazeState = hazeState,
                        blurEnabled = !showOverlay,
                        onClick = expandOverlay,
                        onTogglePlayPause = nowPlayingViewModel::togglePlayPause,
                        onNext = nowPlayingViewModel::skipToNext
                    )
                }
            }

            AnimatedVisibility(
                visible = currentRoute != AppRoute.SEARCH && !showOverlay,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it }
            ) {
                val onDestinationSelected = remember(navController) {
                    { destination: BottomNavDestination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
                val onSearchClick = remember(navController) {
                    {
                        navController.navigate(AppRoute.SEARCH) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
                GlassBottomNavigationBar(
                    selectedDestination = activeDestination,
                    onDestinationSelected = onDestinationSelected,
                    onSearchClick = onSearchClick,
                    hazeState = hazeState,
                    blurEnabled = !showOverlay,
                    cacheKey = activeDestination
                )
            }
        }

        // Full-screen Now Playing Overlay with Vertical-Only Drag-to-Dismiss (Top to Bottom)
        if (showOverlay) {
            BackHandler(enabled = showOverlay) {
                collapseOverlay()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val totalProgress = (dragOffsetY / screenHeightPx).coerceIn(0f, 1f)

                        translationX = 0f
                        translationY = dragOffsetY
                        val overlayScale = 1.0f - (totalProgress * 0.10f)
                        scaleX = overlayScale
                        scaleY = overlayScale
                        alpha = 1.0f - (totalProgress * 0.50f)
                        clip = totalProgress > 0.001f
                        shape = overlayShape
                        shadowElevation = if (totalProgress > 0.01f) 32.dp.toPx() else 0f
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
                                        isNowPlayingExpanded = false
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
                NowPlayingScreen(
                    uiState = nowPlayingState,
                    progressFlow = nowPlayingViewModel.playbackProgress,
                    activeLyricIndexFlow = nowPlayingViewModel.activeLyricIndex,
                    onCollapse = collapseOverlay,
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

        if (optionsTrack != null) {
            val track = optionsTrack!!
            val isFavorite = nowPlayingState.isFavorite && nowPlayingState.currentTrack?.id == track.id
            SongOptionsMenuSheet(
                track = track,
                isFavorite = isFavorite,
                onToggleFavorite = {
                    nowPlayingViewModel.toggleFavoriteForTrack(track.id)
                    optionsTrack = null
                },
                onOpenAddToPlaylist = {
                    addToPlaylistTrack = track
                    optionsTrack = null
                },
                onPlayTrack = {
                    nowPlayingViewModel.playTracks(listOf(track), 0)
                    optionsTrack = null
                },
                onDismiss = { optionsTrack = null }
            )
        }

        if (addToPlaylistTrack != null) {
            val track = addToPlaylistTrack!!
            val userPlaylists by nowPlayingViewModel.userPlaylists.collectAsStateWithLifecycle()
            AddToPlaylistBottomSheet(
                playlists = userPlaylists,
                onSelectPlaylist = { playlistId ->
                    nowPlayingViewModel.addTrackToPlaylist(playlistId, track.id)
                    addToPlaylistTrack = null
                },
                onDismiss = { addToPlaylistTrack = null }
            )
        }
    }
}

@Composable
private fun GlassBottomNavigationBar(
    selectedDestination: BottomNavDestination,
    onDestinationSelected: (BottomNavDestination) -> Unit,
    onSearchClick: () -> Unit,
    hazeState: HazeState,
    blurEnabled: Boolean,
    cacheKey: Any?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Item 1 (Kiri): Kapsul Navigasi Utama (Home, Mix, Library) M3 Navigation Bar Pill
        GlassSurface(
            hazeState = hazeState,
            shape = CircleShape,
            backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
            blurEnabled = blurEnabled,
            cacheKey = cacheKey,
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
                    val itemColor = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val selectedBgModifier = if (selected) {
                        Modifier.background(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        )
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
                                painter = painterResource(destination.iconRes),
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

        // Item 2 (Kanan): Tombol Search FloatingActionButton Bulat (M3 Style)
        GlassSurface(
            hazeState = hazeState,
            shape = CircleShape,
            backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
            blurEnabled = blurEnabled,
            cacheKey = cacheKey,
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
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
