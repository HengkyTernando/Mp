package com.mp.musicplayer.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = GoogleBlueLightPrimary,
    onPrimary = GoogleBlueLightOnPrimary,
    primaryContainer = GoogleBlueLightPrimaryContainer,
    onPrimaryContainer = GoogleBlueLightOnPrimaryContainer,
    secondary = GoogleBlueLightSecondary,
    onSecondary = GoogleBlueLightOnSecondary,
    secondaryContainer = GoogleBlueLightSecondaryContainer,
    onSecondaryContainer = GoogleBlueLightOnSecondaryContainer,
    tertiary = GoogleBlueLightTertiary,
    onTertiary = GoogleBlueLightOnTertiary,
    background = GoogleBlueLightBackground,
    onBackground = GoogleBlueLightOnBackground,
    surface = GoogleBlueLightSurface,
    onSurface = GoogleBlueLightOnSurface,
    surfaceVariant = GoogleBlueLightSurfaceVariant,
    onSurfaceVariant = GoogleBlueLightOnSurfaceVariant,
    outline = GoogleBlueLightOutline,
    outlineVariant = GoogleBlueLightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = GoogleBlueDarkPrimary,
    onPrimary = GoogleBlueDarkOnPrimary,
    primaryContainer = GoogleBlueDarkPrimaryContainer,
    onPrimaryContainer = GoogleBlueDarkOnPrimaryContainer,
    secondary = GoogleBlueDarkSecondary,
    onSecondary = GoogleBlueDarkOnSecondary,
    secondaryContainer = GoogleBlueDarkSecondaryContainer,
    onSecondaryContainer = GoogleBlueDarkOnSecondaryContainer,
    tertiary = GoogleBlueDarkTertiary,
    onTertiary = GoogleBlueDarkOnTertiary,
    background = GoogleBlueDarkBackground,
    onBackground = GoogleBlueDarkOnBackground,
    surface = GoogleBlueDarkSurface,
    onSurface = GoogleBlueDarkOnSurface,
    surfaceVariant = GoogleBlueDarkSurfaceVariant,
    onSurfaceVariant = GoogleBlueDarkOnSurfaceVariant,
    outline = GoogleBlueDarkOutline,
    outlineVariant = GoogleBlueDarkOutlineVariant
)

@Composable
fun OfflineMusicPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
