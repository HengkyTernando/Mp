package com.mp.musicplayer.presentation.navigation

import androidx.annotation.DrawableRes
import com.mp.musicplayer.R

enum class BottomNavDestination(
    val route: String,
    val label: String,
    @DrawableRes val iconRes: Int
) {
    HOME(AppRoute.HOME, "Home", R.drawable.ic_home),
    MIX(AppRoute.MIX, "Mix", R.drawable.ic_graphic_eq),
    LIBRARY(AppRoute.LIBRARY, "Library", R.drawable.ic_library_music)
}
