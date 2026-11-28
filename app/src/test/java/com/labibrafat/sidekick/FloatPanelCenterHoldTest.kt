package com.labibrafat.sidekick

import com.labibrafat.sidekick.ui.features.system.quickball.FloatPanelView
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatPanelCenterHoldTest {

    @Test
    fun stationaryFingerInsideCenterRetainsCenterHold() {
        assertFalse(
            FloatPanelView.shouldCancelCenterHold(
                downRawX = 500f,
                downRawY = 1000f,
                moveRawX = 504f,
                moveRawY = 1003f,
                distFromCenter = 8f,
                centerRadiusPx = 64f,
                slopPx = 28f,
                hoveredIndex = -1,
            ),
        )
    }

    @Test
    fun slowCreepingDragExceedingTotalDisplacementCancelsCenterHold() {
        // Simulates frame-by-frame drift from (500, 1000) to (465, 1000) = 35px > 28px slop
        // even though each per-frame delta was small and still inside centerRadiusPx.
        assertTrue(
            FloatPanelView.shouldCancelCenterHold(
                downRawX = 500f,
                downRawY = 1000f,
                moveRawX = 465f,
                moveRawY = 1000f,
                distFromCenter = 35f,
                centerRadiusPx = 64f,
                slopPx = 28f,
                hoveredIndex = -1,
            ),
        )
    }

    @Test
    fun leavingCenterOrHoveringShortcutCancelsCenterHold() {
        assertTrue(
            FloatPanelView.shouldCancelCenterHold(
                downRawX = 500f,
                downRawY = 1000f,
                moveRawX = 490f,
                moveRawY = 1000f,
                distFromCenter = 70f,
                centerRadiusPx = 64f,
                slopPx = 28f,
                hoveredIndex = -1,
            ),
        )
        assertTrue(
            FloatPanelView.shouldCancelCenterHold(
                downRawX = 500f,
                downRawY = 1000f,
                moveRawX = 495f,
                moveRawY = 1000f,
                distFromCenter = 20f,
                centerRadiusPx = 64f,
                slopPx = 28f,
                hoveredIndex = 2,
            ),
        )
    }
}
