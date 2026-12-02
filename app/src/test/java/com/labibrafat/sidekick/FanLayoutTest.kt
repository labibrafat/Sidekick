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

    @Test
    fun testFanLayoutZeroAndSingleItemAreFinite() {
        val emptyLayout = FanLayout.compute(
            count = 0,
            buttonSize = 48f,
            radius = 90f,
            halfFab = 24f,
            density = 1f,
        )
        assertTrue(emptyLayout.offsets.isEmpty())
        assertTrue(emptyLayout.arcRadius.isFinite() && emptyLayout.arcRadius > 0f)

        val singleLayout = FanLayout.compute(
            count = 1,
            buttonSize = 48f,
            radius = 90f,
            halfFab = 24f,
            density = 1f,
        )
        assertEquals(1, singleLayout.offsets.size)
        val (x, y) = singleLayout.offsets.first()
        assertTrue(x.isFinite() && y.isFinite())
        assertTrue(singleLayout.arcRadius.isFinite() && singleLayout.arcRadius > 0f)
    }

    @Test
    fun testFanLayoutCompactMaxHalfSpanCapsRadius() {
        val layout = FanLayout.compute(
            count = 7,
            buttonSize = 48f,
            radius = 130f,
            halfFab = 24f,
            density = 1f,
            maxHalfSpan = 100f,
        )

        val maxAbsY = layout.offsets.maxOf { kotlin.math.abs(it.second) }
        assertTrue("Expected compact radius <= 105f, got $maxAbsY", maxAbsY <= 105f)
    }
}