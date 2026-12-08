package com.mp.musicplayer.presentation.nowplaying.components

import org.junit.Assert.assertEquals
import org.junit.Test

class AppleMusicLyricsFocusHelperTest {

    @Test
    fun `test active line has alpha 1 and blur 0`() {
        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 5,
            currentLineIndex = 5,
            isSynced = true,
            blurEnabled = true,
            isPlatformBlurSupported = true
        )
        assertEquals(1.0f, focus.alpha, 0.001f)
        assertEquals(0.0f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test upcoming line distance calculation`() {
        // Line 6 when active is 5: distanceFromCurrent = 1 -> distance = 1
        val distance = AppleMusicLyricsFocusHelper.calculateNormalizedDistance(lineIndex = 6, currentLineIndex = 5)
        assertEquals(1, distance)

        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 6,
            currentLineIndex = 5,
            isSynced = true,
            blurEnabled = true,
            isPlatformBlurSupported = true
        )
        assertEquals(0.75f, focus.alpha, 0.001f)
        assertEquals(0.095f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test past line fades and blurs faster`() {
        // Line 4 when active is 5: distanceFromCurrent = -1 -> distance = abs(-1) + 1 = 2
        val distance = AppleMusicLyricsFocusHelper.calculateNormalizedDistance(lineIndex = 4, currentLineIndex = 5)
        assertEquals(2, distance)

        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 4,
            currentLineIndex = 5,
            isSynced = true,
            blurEnabled = true,
            isPlatformBlurSupported = true
        )
        assertEquals(0.50f, focus.alpha, 0.001f)
        assertEquals(0.190f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test pre-roll state has alpha 0 point 6 and blur 0`() {
        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 0,
            currentLineIndex = -1,
            isSynced = true,
            blurEnabled = true,
            isPlatformBlurSupported = true
        )
        assertEquals(0.60f, focus.alpha, 0.001f)
        assertEquals(0.0f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test unsynced lyrics have alpha 1 and blur 0`() {
        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 3,
            currentLineIndex = 3,
            isSynced = false,
            blurEnabled = true,
            isPlatformBlurSupported = true
        )
        assertEquals(1.0f, focus.alpha, 0.001f)
        assertEquals(0.0f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test blur disabled setting`() {
        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 7,
            currentLineIndex = 5,
            isSynced = true,
            blurEnabled = false,
            isPlatformBlurSupported = true
        )
        // Alpha falloff still applies: distance = 2 -> alpha = 1.0 - 0.50 = 0.50
        assertEquals(0.50f, focus.alpha, 0.001f)
        // Blur is forced to 0
        assertEquals(0.0f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test unsupported platform blur`() {
        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 7,
            currentLineIndex = 5,
            isSynced = true,
            blurEnabled = true,
            isPlatformBlurSupported = false
        )
        assertEquals(0.50f, focus.alpha, 0.001f)
        assertEquals(0.0f, focus.blurEm, 0.001f)
    }

    @Test
    fun `test max blur and min alpha clamping`() {
        val focus = AppleMusicLyricsFocusHelper.calculateFocusState(
            lineIndex = 20,
            currentLineIndex = 5,
            isSynced = true,
            blurEnabled = true,
            isPlatformBlurSupported = true
        )
        assertEquals(0.25f, focus.alpha, 0.001f) // Clamped to MIN_LINE_ALPHA
        assertEquals(0.45f, focus.blurEm, 0.001f) // Clamped to BLUR_MAX_EM
    }
}
