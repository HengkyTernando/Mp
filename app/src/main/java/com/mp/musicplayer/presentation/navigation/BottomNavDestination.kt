package com.mp.musicplayer.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(AppRoute.HOME, "Home", Icons.Rounded.Home),
    MIX(AppRoute.MIX, "Mix", Icons.Rounded.GraphicEq),
    LIBRARY(AppRoute.LIBRARY, "Library", Icons.Rounded.LibraryMusic)
}
