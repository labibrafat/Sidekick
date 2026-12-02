// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.hypot

interface GestureListener {
    fun onTouchDown() {}
    fun onTouchCancel() {}
    fun onSingleTap() {}
    fun onDoubleTap() {}
    fun onTripleTap() {}
    fun onLongPress() {}
    fun onSwipeUp() {}
    fun onSwipeDown() {}
    fun onDragMove(dx: Float, dy: Float) {}
    fun onDragEnd() {}
    fun onFlickStart() {}
    fun onFlickMove(rawX: Float, rawY: Float) {}
    fun onFlickEnd() {}
}

internal interface GestureScheduler {
    fun scheduleTap(delayMs: Long, task: Runnable)
    fun cancelTap(task: Runnable)
    fun scheduleLongPress(delayMs: Long, task: Runnable)
    fun cancelLongPress(task: Runnable)
    fun clearAll()
}

internal class QuickBallGestureState(
    private val swipeThreshold: Float,
    private val touchSlop: Float,
    private val tapTimeoutMs: Long = 220L,
    private val longPressTimeoutMs: Long,
    private val scheduler: GestureScheduler,
    private val nowMs: () -> Long,
    private val listenerProvider: () -> GestureListener?,
    private val isGestureEnabled: () -> Boolean,
    private val hasMultiTapGestures: () -> Boolean = { true },
    private val hasDoubleTap: (() -> Boolean)? = null,
    private val hasTripleTap: (() -> Boolean)? = null,
) {
    private var startX = 0f
    private var startY = 0f
    private var downTime = 0L
    private var lastUpTime = 0L
    private var isSwipeTriggered = false
    private var isLongPressTriggered = false
    private var hasExceededTapSlop = false
    private var tapCount = 0

    private val doubleTapEnabled get() = hasDoubleTap?.invoke() ?: hasMultiTapGestures()
    private val tripleTapEnabled get() = hasTripleTap?.invoke() ?: hasMultiTapGestures()

    private val tapRunnable =
        Runnable {
            val count = tapCount
            tapCount = 0
            val listener = listenerProvider()
            when (count) {
                1 -> listener?.onSingleTap()
                2 -> if (doubleTapEnabled) listener?.onDoubleTap() else listener?.onSingleTap()
            }
        }

    private val longPressRunnable =
        Runnable {
            isLongPressTriggered = true
            scheduler.cancelTap(tapRunnable)
            tapCount = 0
            listenerProvider()?.onLongPress()
        }

    fun onTouchEvent(actionMasked: Int, rawX: Float, rawY: Float): Boolean {
        val listener = listenerProvider()
        if (!isGestureEnabled()) {
            return when (actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cleanup()
                    startX = rawX
                    startY = rawY
                    hasExceededTapSlop = false
                    listener?.onTouchDown()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (hypot(rawX - startX, rawY - startY) > touchSlop) {
                        hasExceededTapSlop = true
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!hasExceededTapSlop) {
                        listener?.onSingleTap()
                    } else {
                        listener?.onTouchCancel()
                    }
                    hasExceededTapSlop = false
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    cleanup()
                    listener?.onTouchCancel()
                    true
                }
                else -> false
            }
        }

        val now = nowMs()
        when (actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                scheduler.cancelTap(tapRunnable)
                scheduler.cancelLongPress(longPressRunnable)
                if (tapCount > 0 && now - lastUpTime > tapTimeoutMs) {
                    tapCount = 0
                }
                listener?.onTouchDown()
                startX = rawX
                startY = rawY
                downTime = now
                isSwipeTriggered = false
                isLongPressTriggered = false
                hasExceededTapSlop = false
                scheduler.scheduleLongPress(longPressTimeoutMs, longPressRunnable)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isSwipeTriggered || isLongPressTriggered) return true

                val dx = rawX - startX
                val dy = rawY - startY

                if (hypot(dx, dy) > touchSlop) {
                    hasExceededTapSlop = true
                    scheduler.cancelLongPress(longPressRunnable)
                }

                if (abs(dy) > swipeThreshold && abs(dy) > abs(dx) * 1.5f) {
                    isSwipeTriggered = true
                    scheduler.cancelLongPress(longPressRunnable)
                    scheduler.cancelTap(tapRunnable)
                    tapCount = 0

                    if (dy < 0) {
                        listener?.onSwipeUp()
                    } else {
                        listener?.onSwipeDown()
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                scheduler.cancelLongPress(longPressRunnable)
                if (!isSwipeTriggered && !isLongPressTriggered && !hasExceededTapSlop) {
                    val duration = now - downTime
                    if (duration < longPressTimeoutMs) {
                        tapCount++
                        scheduler.cancelTap(tapRunnable)
                        when {
                            tapCount == 1 && !doubleTapEnabled && !tripleTapEnabled -> {
                                tapCount = 0
                                listener?.onSingleTap()
                            }
                            tapCount == 2 && !tripleTapEnabled -> {
                                tapCount = 0
                                if (doubleTapEnabled) listener?.onDoubleTap() else listener?.onSingleTap()
                            }
                            tapCount >= 3 -> {
                                tapCount = 0
                                when {
                                    tripleTapEnabled -> listener?.onTripleTap()
                                    doubleTapEnabled -> listener?.onDoubleTap()
                                    else -> listener?.onSingleTap()
                                }
                            }
                            else -> {
                                lastUpTime = now
                                scheduler.scheduleTap(tapTimeoutMs, tapRunnable)
                            }
                        }
                    } else {
                        tapCount = 0
                    }
                } else {
                    tapCount = 0
                }
                isSwipeTriggered = false
                isLongPressTriggered = false
                hasExceededTapSlop = false
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cleanup()
                listener?.onTouchCancel()
                return true
            }

            else -> return false
        }
    }

    fun cleanup() {
        scheduler.clearAll()
        tapCount = 0
        isSwipeTriggered = false
        isLongPressTriggered = false
        hasExceededTapSlop = false
    }
}

class QuickBallGestureDetector(
    context: Context,
    var listener: GestureListener? = null,
    var isGestureEnabled: () -> Boolean = { true },
    var hasMultiTapGestures: () -> Boolean = { true },
    var hasDoubleTap: (() -> Boolean)? = null,
    var hasTripleTap: (() -> Boolean)? = null,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val state =
        QuickBallGestureState(
            swipeThreshold = 24f * context.resources.displayMetrics.density,
            touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat(),
            tapTimeoutMs = 220L,
            longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong(),
            scheduler =
                object : GestureScheduler {
                    override fun scheduleTap(delayMs: Long, task: Runnable) {
                        handler.postDelayed(task, delayMs)
                    }

                    override fun cancelTap(task: Runnable) {
                        handler.removeCallbacks(task)
                    }

                    override fun scheduleLongPress(delayMs: Long, task: Runnable) {
                        handler.postDelayed(task, delayMs)
                    }

                    override fun cancelLongPress(task: Runnable) {
                        handler.removeCallbacks(task)
                    }

                    override fun clearAll() {
                        handler.removeCallbacksAndMessages(null)
                    }
                },
            nowMs = SystemClock::uptimeMillis,
            listenerProvider = { listener },
            isGestureEnabled = { isGestureEnabled() },
            hasMultiTapGestures = { hasMultiTapGestures() },
            hasDoubleTap = { hasDoubleTap?.invoke() ?: hasMultiTapGestures() },
            hasTripleTap = { hasTripleTap?.invoke() ?: hasMultiTapGestures() },
        )

    fun onTouchEvent(event: MotionEvent): Boolean =
        state.onTouchEvent(event.actionMasked, event.rawX, event.rawY)

    fun cleanup() {
        state.cleanup()
    }
}
