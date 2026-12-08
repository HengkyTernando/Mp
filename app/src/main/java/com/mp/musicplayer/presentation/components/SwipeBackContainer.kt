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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
 * Reads [progressAnim] strictly inside [graphicsLayer] so predictive back gestures
 * animate purely in the draw phase without recomposing child screens.
 */
@Composable
fun SwipeBackContainer(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable (triggerBack: () -> Unit) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val currentOnBackClick by rememberUpdatedState(onBackClick)
    val progressAnim = remember { Animatable(0f) }

    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val screenWidthPx = remember(density, screenWidthDp) {
        with(density) { screenWidthDp.dp.toPx() }
    }
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val showUnderlay by remember { derivedStateOf { progressAnim.value > 0.001f } }

    val triggerBack: () -> Unit = remember(coroutineScope, progressAnim) {
        {
            coroutineScope.launch {
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 220,
                        easing = FastOutSlowInEasing
                    )
                )
                currentOnBackClick()
            }
        }
    }

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collectLatest { backEvent ->
                progressAnim.snapTo(backEvent.progress)
            }
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 150,
                    easing = LinearOutSlowInEasing
                )
            )
            currentOnBackClick()
        } catch (_: CancellationException) {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 200,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        if (showUnderlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 0.50f * progressAnim.value.coerceIn(0f, 1f)
                    }
                    .background(BackgroundBlack)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = progressAnim.value.coerceIn(0f, 1f)
                    val scale = 1.0f - (progress * 0.10f)
                    translationX = progress * screenWidthPx * 0.12f
                    scaleX = scale
                    scaleY = scale
                    alpha = 1.0f - (progress * 0.20f)
                    clip = progress > 0.001f
                    shape = cardShape
                    shadowElevation = if (progress > 0.01f) 32.dp.toPx() else 0f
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
