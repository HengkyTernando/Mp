package com.mp.musicplayer.presentation.nowplaying.components

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Calculates Apple Music-style shallow depth-of-field focus (blur and alpha) for lyrics.
 *
 * Requirements:
 * - Uniform font size across all lines (no layout shifts).
 * - Active line is sharp (blur = 0) and fully opaque (alpha = 1.0).
 * - Past lines fade/blur faster than upcoming lines (distance = abs(distanceFromCurrent) + 1).
 * - Pre-roll state (currentLineIndex < 0): alpha = 0.6, blur = 0 for all lines.
 * - Unsynced lyrics (!isSynced): alpha = 1.0, blur = 0 for all lines.
 * - Platform gating: blur = 0 on SDK < 31.
 */
object AppleMusicLyricsFocusHelper {

    const val BLUR_PER_LINE_EM = 0.095f
    const val BLUR_MAX_EM = 0.45f
    const val ALPHA_FALLOFF_PER_LINE = 0.25f
    const val MIN_LINE_ALPHA = 0.25f
    const val PRE_ROLL_ALPHA = 0.60f

    data class FocusState(
        val alpha: Float,
        val blurEm: Float
    )

    /**
     * Calculates normalized distance from current active line.
     * Past lines (distanceFromCurrent < 0) fade/blur faster with an extra offset +1.
     */
    fun calculateNormalizedDistance(lineIndex: Int, currentLineIndex: Int): Int {
        val distanceFromCurrent = lineIndex - currentLineIndex
        return if (distanceFromCurrent < 0) {
            abs(distanceFromCurrent) + 1
        } else {
            distanceFromCurrent
        }
    }

    /**
     * Calculates target alpha and blurEm for a given line.
     *
     * @param lineIndex 0-based index of the lyric line
     * @param currentLineIndex 0-based index of the currently active line (-1 if pre-roll / intro)
     * @param isSynced whether the lyrics are timestamped
     * @param blurEnabled whether blur effect setting is enabled
     * @param isPlatformBlurSupported whether platform supports hardware blur (Android 12+ API 31+)
     */
    fun calculateFocusState(
        lineIndex: Int,
        currentLineIndex: Int,
        isSynced: Boolean,
        blurEnabled: Boolean = true,
        isPlatformBlurSupported: Boolean = true
    ): FocusState {
        // 1. Unsynced lyrics: alpha = 1.0, blur = 0
        if (!isSynced) {
            return FocusState(alpha = 1.0f, blurEm = 0.0f)
        }

        // 2. Pre-roll / intro state (no active line yet): alpha = 0.6, blur = 0
        if (currentLineIndex < 0) {
            return FocusState(alpha = PRE_ROLL_ALPHA, blurEm = 0.0f)
        }

        // 3. Active line or distant lines
        val distance = calculateNormalizedDistance(lineIndex, currentLineIndex)

        val targetAlpha = max(1.0f - distance * ALPHA_FALLOFF_PER_LINE, MIN_LINE_ALPHA)

        val targetBlurEm = if (blurEnabled && isPlatformBlurSupported && distance > 0) {
            min(distance * BLUR_PER_LINE_EM, BLUR_MAX_EM)
        } else {
            0.0f
        }

        return FocusState(
            alpha = targetAlpha,
            blurEm = targetBlurEm
        )
    }
}
