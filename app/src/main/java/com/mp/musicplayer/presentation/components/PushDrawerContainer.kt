package com.mp.musicplayer.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * State for controlling the [PushDrawerContainer].
 */
enum class PushDrawerValue {
    Closed,
    Open
}

@Stable
class PushDrawerState(
    initialValue: PushDrawerValue = PushDrawerValue.Closed,
    val animationSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
) {
    private val animatable = Animatable(if (initialValue == PushDrawerValue.Open) 1f else 0f)

    /** Current fraction of drawer opening, from 0.0 (Closed) to 1.0 (Open). */
    val fraction: Float get() = animatable.value.coerceIn(0f, 1f)

    /** True if drawer is currently open or opening. */
    val isOpen: Boolean get() = fraction > 0.5f

    /** True if drawer is animating. */
    val isAnimationRunning: Boolean get() = animatable.isRunning

    val currentValue: PushDrawerValue
        get() = if (fraction > 0.5f) PushDrawerValue.Open else PushDrawerValue.Closed

    suspend fun snapTo(targetFraction: Float) {
        animatable.snapTo(targetFraction.coerceIn(0f, 1f))
    }

    suspend fun open(velocity: Float = 0f) {
        if (velocity != 0f) {
            animatable.animateTo(
                targetValue = 1f,
                initialVelocity = velocity,
                animationSpec = animationSpec
            )
        } else {
            animatable.animateTo(1f, animationSpec = animationSpec)
        }
    }

    suspend fun close(velocity: Float = 0f) {
        if (velocity != 0f) {
            animatable.animateTo(
                targetValue = 0f,
                initialVelocity = velocity,
                animationSpec = animationSpec
            )
        } else {
            animatable.animateTo(0f, animationSpec = animationSpec)
        }
    }

    suspend fun toggle() {
        if (isOpen) close() else open()
    }
}

@Composable
fun rememberPushDrawerState(
    initialValue: PushDrawerValue = PushDrawerValue.Closed
): PushDrawerState {
    return remember { PushDrawerState(initialValue = initialValue) }
}

/**
 * Interactive Push Side Drawer component (Discord-style side drawer transition).
 *
 * - **Push Transition:** Main content is pushed horizontally to the right instead of covered.
 * - **1:1 Gesture Tracking:** Drag anywhere horizontally to push drawer with velocity & 40% snap threshold.
 * - **Dynamic Depth & Corners:** Main screen receives dynamic rounded corners and subtle depth scale when pushed.
 * - **Dimmed Touch Surface:** 15%-20% right portion of main screen remains visible, dimmed, and tap-to-close.
 *
 * @param drawerContent Composable content for the side drawer menu.
 * @param modifier Modifier applied to the outer container.
 * @param drawerState State controlling open/close position.
 * @param drawerWidthFraction Fraction of screen width taken by the drawer (default 0.83f, leaving 17% visible).
 * @param maxCornerRadius Corner radius applied to left edge of main content when pushed (default 20.dp).
 * @param maxDimAlpha Maximum alpha of dimmed overlay on main content when open (default 0.45f).
 * @param mainContent Main screen content.
 */
@Composable
fun PushDrawerContainer(
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    drawerState: PushDrawerState = rememberPushDrawerState(),
    drawerWidthFraction: Float = 0.83f,
    maxCornerRadius: Dp = 20.dp,
    maxDimAlpha: Float = 0.45f,
    mainContent: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullWidthPx = with(density) { maxWidth.toPx() }
        val drawerWidthPx = fullWidthPx * drawerWidthFraction.coerceIn(0.5f, 0.9f)
        val thresholdPx = drawerWidthPx * 0.40f

        val currentFraction = drawerState.fraction
        val currentOffsetX = currentFraction * drawerWidthPx

        val cornerRadius = lerp(0.dp, maxCornerRadius, currentFraction)
        val mainScale = lerp(1.0f, 0.94f, currentFraction)
        val drawerParallaxOffsetPx = (currentFraction - 1f) * (drawerWidthPx * 0.25f)

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Drawer Content (Left side, background layer with subtle parallax)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(with(density) { drawerWidthPx.toDp() })
                    .graphicsLayer {
                        translationX = drawerParallaxOffsetPx
                    }
            ) {
                drawerContent()
            }

            // 2. Main Content (Pushed to the right, sitting on top)
            val velocityTracker = remember { VelocityTracker() }
            val currentDrawerWidthPx by rememberUpdatedState(drawerWidthPx)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(currentOffsetX.roundToInt(), 0) }
                    .graphicsLayer {
                        scaleX = mainScale
                        scaleY = mainScale
                        shadowElevation = with(density) { lerp(0.dp, 16.dp, currentFraction).toPx() }
                    }
                    .clip(RoundedCornerShape(topStart = cornerRadius, bottomStart = cornerRadius))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                            },
                            onDragEnd = {
                                val targetWidthPx = currentDrawerWidthPx
                                val currentThresholdPx = targetWidthPx * 0.40f
                                val velocity = velocityTracker.calculateVelocity().x
                                val isFlingOpen = velocity > 1000f
                                val isFlingClose = velocity < -1000f
                                val isPastThreshold = drawerState.fraction * targetWidthPx > currentThresholdPx

                                coroutineScope.launch {
                                    val normalizedVelocity = if (targetWidthPx > 0f) velocity / targetWidthPx else 0f
                                    when {
                                        isFlingOpen -> drawerState.open(normalizedVelocity)
                                        isFlingClose -> drawerState.close(normalizedVelocity)
                                        isPastThreshold -> drawerState.open(normalizedVelocity)
                                        else -> drawerState.close(normalizedVelocity)
                                    }
                                }
                            },
                            onDragCancel = {
                                val targetWidthPx = currentDrawerWidthPx
                                val currentThresholdPx = targetWidthPx * 0.40f
                                coroutineScope.launch {
                                    val isPastThreshold = drawerState.fraction * targetWidthPx > currentThresholdPx
                                    if (isPastThreshold) drawerState.open() else drawerState.close()
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val targetWidthPx = currentDrawerWidthPx
                                if (targetWidthPx > 0f) {
                                    val newOffsetX = (drawerState.fraction * targetWidthPx + dragAmount)
                                        .coerceIn(0f, targetWidthPx)
                                    val newFraction = newOffsetX / targetWidthPx
                                    coroutineScope.launch {
                                        drawerState.snapTo(newFraction)
                                    }
                                }
                            }
                        )
                    }
            ) {
                mainContent()

                // 3. Dimmed Overlay & Tap-to-Close listener when drawer is open
                if (currentFraction > 0f) {
                    val dimAlpha = maxDimAlpha * currentFraction
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = dimAlpha))
                            .then(
                                if (drawerState.isOpen) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            coroutineScope.launch { drawerState.close() }
                                        }
                                    )
                                } else Modifier
                            )
                    )
                }
            }
        }
    }
}
