package com.mp.musicplayer.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Unified Parallax Interactive Pop Transition Layout.
 *
 * Wraps detail screens with iOS-style 1:1 drag-to-pop, parallax background effect,
 * velocity & threshold snapping, dynamic scrim & elevation, and Predictive Back sync.
 */
@Composable
fun SwipeBackContainer(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundContent: (@Composable () -> Unit)? = null,
    content: @Composable (triggerBack: () -> Unit) -> Unit
) {
    InteractiveParallaxPopLayout(
        onPop = onBackClick,
        modifier = modifier,
        enabled = enabled,
        parallaxFactor = 0.30f,
        thresholdFraction = 0.22f,
        maxScrimAlpha = 0.40f,
        backgroundContent = backgroundContent,
        detailContent = content
    )
}

/**
 * Overload for components passing content without explicitly referencing `triggerBack`.
 */
@Composable
fun SwipeBackContainer(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    SwipeBackContainer(
        onBackClick = onBackClick,
        modifier = modifier,
        enabled = enabled,
        backgroundContent = backgroundContent
    ) { _ ->
        content()
    }
}
