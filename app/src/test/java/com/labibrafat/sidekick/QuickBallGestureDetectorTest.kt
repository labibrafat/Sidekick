package com.labibrafat.sidekick

import android.view.MotionEvent
import com.labibrafat.sidekick.ui.features.system.quickball.GestureListener
import com.labibrafat.sidekick.ui.features.system.quickball.GestureScheduler
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallGestureState
import org.junit.Assert.assertEquals
import org.junit.Test

class QuickBallGestureDetectorTest {

    private class FakeScheduler(var nowMs: Long = 0L) : GestureScheduler {
        private data class ScheduledTask(val runAtMs: Long, val task: Runnable)

        private var tapTask: ScheduledTask? = null
        private var longPressTask: ScheduledTask? = null

        override fun scheduleTap(delayMs: Long, task: Runnable) {
            tapTask = ScheduledTask(nowMs + delayMs, task)
        }

        override fun cancelTap(task: Runnable) {
            if (tapTask?.task === task) tapTask = null
        }

        override fun scheduleLongPress(delayMs: Long, task: Runnable) {
            longPressTask = ScheduledTask(nowMs + delayMs, task)
        }

        override fun cancelLongPress(task: Runnable) {
            if (longPressTask?.task === task) longPressTask = null
        }

        override fun clearAll() {
            tapTask = null
            longPressTask = null
        }

        fun advanceBy(deltaMs: Long) {
            advanceTo(nowMs + deltaMs)
        }

        fun advanceTo(targetMs: Long) {
            while (true) {
                val nextTap = tapTask
                val nextLong = longPressTask
                val earliest = listOfNotNull(nextTap, nextLong)
                    .filter { it.runAtMs <= targetMs }
                    .minByOrNull { it.runAtMs } ?: break
                nowMs = earliest.runAtMs
                if (earliest === tapTask) {
                    tapTask = null
                } else {
                    longPressTask = null
                }
                earliest.task.run()
            }
            nowMs = targetMs
        }
    }

    private fun createHarness(
        enabled: Boolean = true,
        hasMultiTapGestures: Boolean = true,
        hasDoubleTap: Boolean = hasMultiTapGestures,
        hasTripleTap: Boolean = hasMultiTapGestures,
    ): Triple<QuickBallGestureState, FakeScheduler, MutableList<String>> {
        val scheduler = FakeScheduler()
        val events = mutableListOf<String>()
        val listener =
            object : GestureListener {
                override fun onTouchDown() {
                    events += "down"
                }

                override fun onTouchCancel() {
                    events += "cancel"
                }

                override fun onSingleTap() {
                    events += "single"
                }

                override fun onDoubleTap() {
                    events += "double"
                }

                override fun onTripleTap() {
                    events += "triple"
                }

                override fun onLongPress() {
                    events += "long"
                }

                override fun onSwipeUp() {
                    events += "swipeUp"
                }

                override fun onSwipeDown() {
                    events += "swipeDown"
                }
            }
        val state =
            QuickBallGestureState(
                swipeThreshold = 48f,
                touchSlop = 16f,
                tapTimeoutMs = 220L,
                longPressTimeoutMs = 400L,
                scheduler = scheduler,
                nowMs = { scheduler.nowMs },
                listenerProvider = { listener },
                isGestureEnabled = { enabled },
                hasDoubleTap = { hasDoubleTap },
                hasTripleTap = { hasTripleTap },
            )
        return Triple(state, scheduler, events)
    }

    @Test
    fun singleTapFiresImmediatelyWhenMultiTapDisabled() {
        val (state, scheduler, events) = createHarness(enabled = true, hasMultiTapGestures = false)

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(40L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)

        assertEquals(listOf("down", "single"), events)
    }

    @Test
    fun singleTapFiresAfterTapTimeout() {
        val (state, scheduler, events) = createHarness()

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(50L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)
        assertEquals(listOf("down"), events)

        scheduler.advanceBy(220L)
        assertEquals(listOf("down", "single"), events)
    }

    @Test
    fun holdingSecondPressPastTapTimeoutDoesNotFireStaleSingleTapAndProducesDoubleTap() {
        val (state, scheduler, events) = createHarness()

        // First quick tap: DOWN at 0ms, UP at 40ms (tap timer scheduled for 260ms)
        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(40L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)

        // Second press starts at 140ms and stays held past 260ms until 340ms (< 400ms long press)
        scheduler.advanceBy(100L)
        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(200L) // t = 340ms: original tap timer (260ms) would have fired here if uncancelled!
        assertEquals(listOf("down", "down"), events)

        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)
        scheduler.advanceBy(220L)
        assertEquals(listOf("down", "down", "double"), events)
    }

    @Test
    fun holdingSecondPressIntoLongPressOnlyFiresLongPress() {
        val (state, scheduler, events) = createHarness()

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(40L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)

        scheduler.advanceBy(80L) // t = 120ms
        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(400L) // t = 520ms -> long press fires; single tap must NOT fire at 260ms
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)
        scheduler.advanceBy(300L)

        assertEquals(listOf("down", "down", "long"), events)
    }

    @Test
    fun tripleTapResetsTapCountCleanly() {
        val (state, scheduler, events) = createHarness()

        repeat(3) {
            state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
            scheduler.advanceBy(30L)
            state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)
            scheduler.advanceBy(40L)
        }
        scheduler.advanceBy(300L)

        assertEquals(listOf("down", "down", "down", "triple"), events)
    }

    @Test
    fun cleanupResetsTapCountSoNextTapIsSingleTap() {
        val (state, scheduler, events) = createHarness()

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(30L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)

        state.cleanup()

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(30L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)
        scheduler.advanceBy(220L)

        assertEquals(listOf("down", "down", "single"), events)
    }

    @Test
    fun doubleTapFiresImmediatelyWhenOnlyDoubleTapConfigured() {
        val (state, scheduler, events) = createHarness(enabled = true, hasDoubleTap = true, hasTripleTap = false)

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(30L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)
        scheduler.advanceBy(50L)

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(30L)
        state.onTouchEvent(MotionEvent.ACTION_UP, 100f, 100f)

        // Immediately dispatched without waiting another 220ms for triple tap
        assertEquals(listOf("down", "down", "double"), events)
    }

    @Test
    fun dragBeyondSlopWhenGesturesDisabledDoesNotTriggerSingleTap() {
        val (state, scheduler, events) = createHarness(enabled = false)

        state.onTouchEvent(MotionEvent.ACTION_DOWN, 100f, 100f)
        scheduler.advanceBy(20L)
        state.onTouchEvent(MotionEvent.ACTION_MOVE, 130f, 100f) // 30px > 16px slop
        state.onTouchEvent(MotionEvent.ACTION_UP, 130f, 100f)

        assertEquals(listOf("down", "cancel"), events)
    }
}
