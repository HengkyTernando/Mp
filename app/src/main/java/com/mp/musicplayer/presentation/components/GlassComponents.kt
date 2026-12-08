package com.mp.musicplayer.presentation.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Material 3 Frosted Surface / Card with Haze blur fallback on Android 12+.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun GlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
    blurRadius: Dp = 16.dp,
    downsampleFactor: Float = 0.5f,
    blurEnabled: Boolean = true,
    cacheKey: Any? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val clampedScale = downsampleFactor.coerceIn(0.25f, 1.0f)
    val fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val glassModifier = if (supportsHardwareBlur) {
        val hazeStyle = remember(backgroundColor, blurRadius, cacheKey) {
            HazeStyle(
                backgroundColor = fallbackColor,
                tint = HazeTint(backgroundColor),
                blurRadius = blurRadius,
                fallbackTint = HazeTint(fallbackColor.copy(alpha = 0.90f))
            )
        }
        modifier
            .clip(shape)
            .hazeEffect(state = hazeState, style = hazeStyle) {
                this.blurEnabled = blurEnabled
                this.inputScale = HazeInputScale.Fixed(clampedScale)
            }
            .border(width = 1.dp, color = borderColor, shape = shape)
    } else {
        modifier
            .clip(shape)
            .background(fallbackColor.copy(alpha = 0.90f))
            .background(backgroundColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
    }

    Box(
        modifier = glassModifier,
        content = content
    )
}

/**
 * Material 3 Card wrapper with optional click handling.
 */
@Composable
fun GlassCard(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
    blurRadius: Dp = 16.dp,
    downsampleFactor: Float = 0.5f,
    blurEnabled: Boolean = true,
    cacheKey: Any? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    GlassSurface(
        hazeState = hazeState,
        modifier = clickModifier,
        shape = shape,
        backgroundColor = backgroundColor,
        borderColor = borderColor,
        blurRadius = blurRadius,
        downsampleFactor = downsampleFactor,
        blurEnabled = blurEnabled,
        cacheKey = cacheKey,
        content = content
    )
}

/**
 * Material 3 Pill Filter Chip with smooth selection animations.
 */
@Composable
fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "FilterPillContainerColor"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
        },
        label = "FilterPillBorderColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "FilterPillContentColor"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Formats track duration in milliseconds into m:ss or h:mm:ss without regex/Formatter overhead.
 */
fun formatTrackDuration(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L

    return buildString(8) {
        if (hours > 0L) {
            append(hours)
            append(':')
            if (minutes < 10L) append('0')
        }
        append(minutes)
        append(':')
        if (seconds < 10L) append('0')
        append(seconds)
    }
}
