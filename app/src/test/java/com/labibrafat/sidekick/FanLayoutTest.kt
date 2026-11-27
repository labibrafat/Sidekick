package com.labibrafat.sidekick

import com.labibrafat.sidekick.ui.features.system.quickball.FanLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FanLayoutTest {

    @Test
    fun testFanLayoutOffsetsCountAndDirection() {
        val count = 5
        val layout = FanLayout.compute(
            count = count,
            buttonSize = 48f,
            radius = 90f,
            halfFab = 24f,
            density = 1f,
        )

        assertEquals(count, layout.offsets.size)

        // Base offsets fan to the left (negative X) for right-edge docking
        for ((offsetX, _) in layout.offsets) {
            assertTrue("Expected x <= 0 in base right-edge layout, got $offsetX", offsetX <= 0f)
        }
    }

    @Test
    fun testFanLayoutDualRingForSevenItems() {
        val count = 7
        val layout = FanLayout.compute(
            count = count,
            buttonSize = 48f,
            radius = 90f,
            halfFab = 24f,
            density = 1f,
        )

        assertEquals(count, layout.offsets.size)
        assertTrue(layout.arcRadius > 0f)
    }
}