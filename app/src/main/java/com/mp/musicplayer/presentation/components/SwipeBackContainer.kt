package com.mp.musicplayer.presentation.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mp.musicplayer.presentation.theme.BackgroundBlack
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Unified Predictive Back Animation Container (Android 15 / SDK 35).
 *
 * Handles system back gestures via [PredictiveBackHandler] and toolbar/programmatic
 * back clicks with a consistent scale + fade + morphing corner radius animation.
 *
 * Animation Parameters:
 * - Progress: 0.0f (inactive) to 1.0f (fully popped)
 * - Scale: 1.0f -> 0.90f
 * - Alpha: 1.0f -> 0.80f
 * - Translation X: 0 -> 12% screen width
 * - Corner Radius: 0.dp -> 24.dp
 * - Underlay Scrim: 0.0f -> 0.50f alpha
 */
@Composable
fun SwipeBackContainer(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable (triggerBack: () -> Unit) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val progressAnim = remember { Animatable(0f) }

    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

    // Helper for toolbar / non-gesture back trigger
    val triggerBack: () -> Unit = {
        coroutineScope.launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 220,
                    easing = FastOutSlowInEasing
                )
            )
            onBackClick()
        }
    }

    // Android 15 Predictive Back Handler integration
    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            // Track system predictive gesture progress continuously
            progressFlow.collectLatest { backEvent ->
                progressAnim.snapTo(backEvent.progress)
            }
            // User released gesture to complete back navigation
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 150,
                    easing = LinearOutSlowInEasing
                )
            )
            onBackClick()
        } catch (_: CancellationException) {
            // User cancelled gesture (dragged back to edge) - smoothly reset state
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 200,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val progress = progressAnim.value.coerceIn(0f, 1f)
    val scale = 1.0f - (progress * 0.10f)
    val alpha = 1.0f - (progress * 0.20f)
    val translationX = progress * screenWidthPx * 0.12f
    val cornerRadiusDp = 24.dp * progress
    val underlayAlpha = 0.50f * progress

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        // Underlay Preview Background Layer
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundBlack.copy(alpha = underlayAlpha))
            )
        }

        // Active Card Content Layer
        val cardShape = RoundedCornerShape(cornerRadiusDp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.translationX = translationX
                    this.scaleX = scale
                    this.scaleY = scale
                    this.alpha = alpha
                    this.clip = cornerRadiusDp.value > 0f
                    this.shape = cardShape
                    this.shadowElevation = if (progress > 0.01f) 32.dp.toPx() else 0f
                }
        ) {
            content(triggerBack)
        }
    }
}

/**
 * Overload for components passing content without explicitly referencing `triggerBack`.
 */
@Composable
fun SwipeBackContainer(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    SwipeBackContainer(
        onBackClick = onBackClick,
        modifier = modifier,
        enabled = enabled
    ) { _ ->
        content()
    }
}
