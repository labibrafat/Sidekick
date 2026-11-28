package com.labibrafat.sidekick

import com.labibrafat.sidekick.services.handlers.SidekickHandler
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoCollapseDelayTest {

    @Test
    fun configuredHalfSecondIsHonoredWithoutInflation() {
        assertEquals(500L, SidekickHandler.computeStashDelayMs(configuredDelayMs = 500L))
    }

    @Test
    fun elapsedMenuCollapseAnimationTimeIsSubtractedFromDelay() {
        assertEquals(
            168L,
            SidekickHandler.computeStashDelayMs(
                configuredDelayMs = 500L,
                elapsedSinceCollapseMs = 332L,
            ),
        )
        assertEquals(
            0L,
            SidekickHandler.computeStashDelayMs(
                configuredDelayMs = 500L,
                elapsedSinceCollapseMs = 650L,
            ),
        )
    }

    @Test
    fun delayIsClampedToValidRange() {
        assertEquals(500L, SidekickHandler.computeStashDelayMs(configuredDelayMs = 100L))
        assertEquals(8000L, SidekickHandler.computeStashDelayMs(configuredDelayMs = 12000L))
    }
}
