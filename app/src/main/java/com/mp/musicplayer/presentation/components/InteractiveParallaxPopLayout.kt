package com.mp.musicplayer.presentation.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mp.musicplayer.presentation.theme.BackgroundBlack
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

/**
 * Controller state for [InteractiveParallaxPopLayout].
 * Uses a snappy critically damped spring spec for fast ~200ms completion.
 */
@Stable
class InteractiveParallaxPopState(
    initialProgress: Float = 1f,
    val animationSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
) {
    internal val animatable = Animatable(initialProgress)

    /** Current dismissal progress from 0.0 (Fully Active) to 1.0 (Fully Popped/Dismissed). */
    val progress: Float get() = animatable.value.coerceIn(0f, 1f)

    /** True if the pop dismissal or enter animation is currently running. */
    val isAnimating: Boolean get() = animatable.isRunning

    suspend fun snapTo(targetProgress: Float) {
        animatable.snapTo(targetProgress.coerceIn(0f, 1f))
    }

    suspend fun animateToActive(velocity: Float = 0f) {
        if (velocity != 0f) {
            animatable.animateTo(0f, initialVelocity = velocity, animationSpec = animationSpec)
        } else {
            animatable.animateTo(0f, animationSpec = animationSpec)
        }
    }

    suspend fun animateToDismissed(velocity: Float = 0f) {
        if (velocity != 0f) {
            animatable.animateTo(1f, initialVelocity = velocity, animationSpec = animationSpec)
        } else {
            animatable.animateTo(1f, animationSpec = animationSpec)
        }
    }
}

@Composable
fun rememberInteractiveParallaxPopState(initialProgress: Float = 1f): InteractiveParallaxPopState {
    return remember { InteractiveParallaxPopState(initialProgress = initialProgress) }
}

/**
 * iOS-style Lightweight Interactive Parallax Pop & Push Transition layout.
 *
 * Optimized for fast flick gesture detection and one-thumb usage:
 * - **Fast Flick Detection:** `velocityX >= 450 dp/s` & drag > 12dp immediately closes screen (even on 15dp-30dp short flicks).
 * - **Projected End Position:** Uses momentum `projectedX = dragOffset + (velocityX * 0.15f)` for fluid exit.
 * - **Pointer Event Interception:** Intercepts horizontal drags on `PointerEventPass.Initial` (slop: 6dp, dx > 1.1 * dy) before vertical lists.
 * - **Distance Threshold:** 22% screen width.
 * - **Symmetrical Parallax:** Smooth Push-In (Enter) and Pop-Out (Exit).
 *
 * @param onPop Triggered when the pop transition completes (e.g. `navController.popBackStack()`).
 * @param modifier Modifier applied to the layout container.
 * @param enabled True if interactive swipe-to-dismiss is enabled.
 * @param animateEnter True to automatically animate push-in on initial composition.
 * @param parallaxFactor Ratio of background movement relative to screen width (default 0.30f).
 * @param thresholdFraction Drag distance threshold fraction to trigger pop (default 0.22f / 22%).
 * @param maxScrimAlpha Maximum opacity of dark overlay over background screen (default 0.40f).
 * @param backgroundContent Content for the background layer (e.g., Library / Home Screen).
 * @param detailContent Content for the active detail screen.
 */
@Composable
fun InteractiveParallaxPopLayout(
    onPop: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animateEnter: Boolean = true,
    parallaxFactor: Float = 0.30f,
    thresholdFraction: Float = 0.22f,
    maxScrimAlpha: Float = 0.40f,
    state: InteractiveParallaxPopState = rememberInteractiveParallaxPopState(initialProgress = if (animateEnter) 1f else 0f),
    backgroundContent: (@Composable () -> Unit)? = null,
    detailContent: @Composable (triggerPop: () -> Unit) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val currentOnPop by rememberUpdatedState(onPop)

    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val screenWidthPx = remember(density, screenWidthDp) {
        with(density) { screenWidthDp.dp.toPx() }
    }

    // Smooth Push-In Enter Transition upon initial mount
    LaunchedEffect(animateEnter) {
        if (animateEnter && state.progress > 0.001f) {
            state.animateToActive()
        }
    }

    val triggerPop: () -> Unit = remember(coroutineScope, state) {
        {
            coroutineScope.launch {
                state.animateToDismissed()
                currentOnPop()
            }
        }
    }

    // Synchronize System Predictive Back gestures (Android 14/15)
    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collectLatest { backEvent ->
                state.snapTo(backEvent.progress)
            }
            state.animateToDismissed()
            currentOnPop()
        } catch (_: CancellationException) {
            state.animateToActive()
        }
    }

    val velocityTracker = remember { VelocityTracker() }

    val currentEnabled by rememberUpdatedState(enabled)
    val currentScreenWidthPx by rememberUpdatedState(screenWidthPx)
    val currentThresholdFraction by rememberUpdatedState(thresholdFraction)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        val currentProgress = state.progress

        // 1. Background Screen Layer (with Parallax & Scrim)
        if (backgroundContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = -parallaxFactor * (1.0f - currentProgress) * currentScreenWidthPx
                    }
            ) {
                backgroundContent()

                val scrimAlpha = maxScrimAlpha * (1.0f - currentProgress)
                if (scrimAlpha > 0.001f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = scrimAlpha))
                    )
                }
            }
        }

        // 2. Foreground Detail Screen Layer (High-Sensitivity Gesture Interception + Fast Flick & Momentum)
        val cornerRadius = 16.dp * currentProgress

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = currentProgress * currentScreenWidthPx
                    shadowElevation = if (currentProgress > 0.001f) 16.dp.toPx() else 0f
                }
                .clip(RoundedCornerShape(topStart = cornerRadius, bottomStart = cornerRadius))
                .pointerInput(Unit) {
                    if (!currentEnabled) return@pointerInput

                    val minFlickDistancePx = 12.dp.toPx()
                    val velocityThresholdPx = 450.dp.toPx() // ~450 dp/s low latency fling
                    val slopThresholdPx = 6.dp.toPx()

                    awaitEachGesture {
                        val targetWidthPx = currentScreenWidthPx
                        val targetThresholdFraction = currentThresholdFraction
                        val thresholdPx = targetWidthPx * targetThresholdFraction

                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        val downPosition = down.position
                        var isDraggingHorizontal = false
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        var isPointerUp = false

                        while (!isPointerUp) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (change.pressed) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val dx = change.position.x - downPosition.x
                                val dy = change.position.y - downPosition.y

                                if (!isDraggingHorizontal) {
                                    if (dx > slopThresholdPx && dx > abs(dy) * 1.1f) {
                                        isDraggingHorizontal = true
                                        change.consume()
                                    }
                                } else {
                                    change.consume()
                                    val newProgress = (dx / targetWidthPx).coerceIn(0f, 1f)
                                    coroutineScope.launch {
                                        state.snapTo(newProgress)
                                    }
                                }
                            } else {
                                isPointerUp = true
                                if (isDraggingHorizontal) {
                                    change.consume()
                                }
                            }
                        }

                        if (isDraggingHorizontal) {
                            val targetWidthPx = currentScreenWidthPx
                            val targetThresholdFraction = currentThresholdFraction
                            val thresholdPx = targetWidthPx * targetThresholdFraction

                            val velocityX = velocityTracker.calculateVelocity().x
                            val currentDragOffsetPx = state.progress * targetWidthPx
                            val projectedX = currentDragOffsetPx + (velocityX * 0.15f)

                            val isFastFlick = velocityX >= velocityThresholdPx && currentDragOffsetPx > minFlickDistancePx
                            val isFlingCancel = velocityX <= -velocityThresholdPx
                            val isPastThreshold = currentDragOffsetPx >= thresholdPx
                            val isProjectedPop = projectedX >= thresholdPx && velocityX > 200f

                            val normalizedVelocity = if (targetWidthPx > 0f) velocityX / targetWidthPx else 0f

                            coroutineScope.launch {
                                when {
                                    isFlingCancel -> {
                                        state.animateToActive(normalizedVelocity)
                                    }
                                    isFastFlick || isPastThreshold || isProjectedPop -> {
                                        state.animateToDismissed(normalizedVelocity)
                                        currentOnPop()
                                    }
                                    else -> {
                                        state.animateToActive(normalizedVelocity)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            detailContent(triggerPop)
        }
    }
}

/**
 * Overload for components passing detail content without referencing `triggerPop`.
 */
@Composable
fun InteractiveParallaxPopLayout(
    onPop: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animateEnter: Boolean = true,
    parallaxFactor: Float = 0.30f,
    thresholdFraction: Float = 0.22f,
    maxScrimAlpha: Float = 0.40f,
    state: InteractiveParallaxPopState = rememberInteractiveParallaxPopState(initialProgress = if (animateEnter) 1f else 0f),
    backgroundContent: (@Composable () -> Unit)? = null,
    detailContent: @Composable () -> Unit
) {
    InteractiveParallaxPopLayout(
        onPop = onPop,
        modifier = modifier,
        enabled = enabled,
        animateEnter = animateEnter,
        parallaxFactor = parallaxFactor,
        thresholdFraction = thresholdFraction,
        maxScrimAlpha = maxScrimAlpha,
        state = state,
        backgroundContent = backgroundContent
    ) { _ ->
        detailContent()
    }
}
