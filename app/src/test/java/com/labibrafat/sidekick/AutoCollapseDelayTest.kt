package com.labibrafat.sidekick

import com.labibrafat.sidekick.services.handlers.SidekickHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoCollapseDelayTest {

    @Test
    fun configuredHalfSecondIsHonoredWithoutInflation() {
        assertEquals(500L, SidekickHandler.computeStashDelayMs(configuredDelayMs = 500L))
    }

    @Test
    fun delayIsClampedToValidRange() {
        assertEquals(500L, SidekickHandler.computeStashDelayMs(configuredDelayMs = 100L))
        assertEquals(5000L, SidekickHandler.computeStashDelayMs(configuredDelayMs = 12000L))
    }

    @Test
    fun inactivityTimerDoesNotStartWhileTouchingOrDraggingBall() {
        assertTrue(
            SidekickHandler.shouldStartInactivityTimer(
                stickToEdge = true,
                isExpanded = false,
                isDragging = false,
                isTouchingFab = false,
            ),
        )
        assertFalse(
            SidekickHandler.shouldStartInactivityTimer(
                stickToEdge = true,
                isExpanded = false,
                isDragging = false,
                isTouchingFab = true,
            ),
        )
        assertFalse(
            SidekickHandler.shouldStartInactivityTimer(
                stickToEdge = true,
                isExpanded = false,
                isDragging = true,
                isTouchingFab = false,
            ),
        )
        assertFalse(
            SidekickHandler.shouldStartInactivityTimer(
                stickToEdge = true,
                isExpanded = true,
                isDragging = false,
                isTouchingFab = false,
            ),
        )
    }
}
