package com.labibrafat.sidekick

import com.labibrafat.sidekick.core.FanLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FanLayoutTest {

    @Test
    fun testFanLayoutOffsetsCount() {
        val count = 5
        val offsetsRight = FanLayout.computeOffsets(count, 120f, isOnRight = true)
        val offsetsLeft = FanLayout.computeOffsets(count, 120f, isOnRight = false)

        assertEquals(count, offsetsRight.size)
        assertEquals(count, offsetsLeft.size)

        // For right edge, all X offsets should project to the left (negative X)
        for (offset in offsetsRight) {
            assertTrue("Expected x <= 0 on right edge, got ${offset.first}", offset.first <= 0f)
        }

        // For left edge, all X offsets should project to the right (positive X)
        for (offset in offsetsLeft) {
            assertTrue("Expected x >= 0 on left edge, got ${offset.first}", offset.first >= 0f)
        }
    }

    @Test
    fun testFanLayoutMaxReach() {
        val radius = 130f
        val maxReach = FanLayout.computeMaxReach(radius)
        assertTrue(maxReach >= radius)
    }
}
