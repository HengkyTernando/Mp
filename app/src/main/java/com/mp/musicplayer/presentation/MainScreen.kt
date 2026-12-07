package com.mp.musicplayer.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.mp.musicplayer.presentation.browse.BrowseScreen
import com.mp.musicplayer.presentation.components.GlassSurface
import com.mp.musicplayer.presentation.components.MiniPlayer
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

@OptIn(ExperimentalMaterial3Api::class)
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

    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)

    val isExpanded = sheetState.currentValue == SheetValue.Expanded ||
        sheetState.targetValue == SheetValue.Expanded

    BackHandler(enabled = isExpanded) {
        coroutineScope.launch {
            sheetState.partialExpand()
        }
    }

    val activeDestination = when (currentRoute) {
        AppRoute.MIX, AppRoute.PLAYLIST_DETAIL -> BottomNavDestination.MIX
        AppRoute.LIBRARY, AppRoute.ALBUM_DETAIL -> BottomNavDestination.LIBRARY
        else -> BottomNavDestination.HOME
    }

    val peekHeightDp = if (activeTrack != null) {
        if (currentRoute == AppRoute.SEARCH) 88.dp else 162.dp
    } else {
        0.dp
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = peekHeightDp,
        sheetSwipeEnabled = activeTrack != null,
        sheetContainerColor = Color.Transparent,
        sheetContentColor = TextPrimary,
        sheetDragHandle = null,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetContent = {
            Box(modifier = Modifier.fillMaxSize()) {
                NowPlayingScreen(
                    uiState = nowPlayingState,
                    onCollapse = {
                        coroutineScope.launch {
                            sheetState.partialExpand()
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

                if (activeTrack != null && sheetState.targetValue == SheetValue.PartiallyExpanded) {
                    MiniPlayer(
                        track = activeTrack,
                        isPlaying = nowPlayingState.isPlaying,
                        progress = nowPlayingState.progress,
                        hazeState = hazeState,
                        onClick = {
                            coroutineScope.launch {
                                sheetState.expand()
                            }
                        },
                        onTogglePlayPause = nowPlayingViewModel::togglePlayPause,
                        onNext = nowPlayingViewModel::skipToNext,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize(),
        containerColor = BackgroundBlack
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Base navigation host marked as Haze source so floating glass elements blur content behind them.
            NavHost(
                navController = navController,
                startDestination = AppRoute.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            ) {
                composable(AppRoute.HOME) {
                    LibraryScreen(
                        onTrackClick = { track, queue ->
                            val startIndex = queue.indexOfFirst { it.id == track.id }
                                .takeIf { it >= 0 } ?: 0
                            nowPlayingViewModel.playTracks(
                                tracks = queue,
                                startIndex = startIndex
                            )
                            coroutineScope.launch {
                                sheetState.expand()
                            }
                        },
                        onSearchClick = {
                            navController.navigate(AppRoute.SEARCH)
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
                    BrowseScreen(
                        onAlbumClick = { albumId ->
                            navController.navigate(AppRoute.albumDetail(albumId))
                        }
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
                            coroutineScope.launch {
                                sheetState.expand()
                            }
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
                            coroutineScope.launch {
                                sheetState.expand()
                            }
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
                            coroutineScope.launch {
                                sheetState.expand()
                            }
                        }
                    )
                }
            }

            // Glass Bottom Navigation Row (Hidden on Search Screen)
            AnimatedVisibility(
                visible = currentRoute != AppRoute.SEARCH,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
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
