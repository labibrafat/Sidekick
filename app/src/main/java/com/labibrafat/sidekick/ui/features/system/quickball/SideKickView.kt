// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import com.labibrafat.sidekick.data.repository.SettingsRepository
import kotlin.math.abs
import kotlin.math.hypot

class SideKickView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val settings = SettingsRepository(context)
    private val density = context.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val pillRenderer = EdgePillRenderer()

    private var pressProgress = 0f
    private var pressAnimator: ValueAnimator? = null

    private var startX = 0f
    private var startY = 0f
    private var isFlicking = false

    var onRight: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                postInvalidate()
            }
        }

    var listener: GestureListener?
        get() = gestureDetector.listener
        set(value) {
            gestureDetector.listener = value
        }

    private var cachedColors = QuickBallTheme.resolveColors(context, settings)
    private var cachedPillAlpha = settings.getQuickBallPillAlpha()
    private var cachedBorderWidthPx =
        if (settings.isQuickBallBorderEnabled()) settings.getQuickBallBorderWidth() * density else 0f
    private var cachedStrokeWidthPx = (settings.getQuickBallPillThickness() * density).coerceAtLeast(1f)
    private var cachedEdgeOffsetPx = settings.getQuickBallPillEdgeOffset() * density
    private var cachedPillStyle = QuickBallPillStyle.fromName(settings.getQuickBallPillStyle())

    private val gestureDetector by lazy {
        QuickBallGestureDetector(
            context = context,
            isGestureEnabled = { settings.isQuickBallGesturesEnabled() },
            hasDoubleTap = { settings.getQuickBallGestureAction("DOUBLE_TAP") != null },
            hasTripleTap = { settings.getQuickBallGestureAction("TRIPLE_TAP") != null },
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        pillRenderer.draw(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            density = density,
            style = cachedPillStyle,
            onRight = onRight,
            colors = cachedColors,
            alphaFraction = cachedPillAlpha,
            strokeWidthPx = cachedStrokeWidthPx,
            edgeOffsetPx = cachedEdgeOffsetPx,
            borderWidthPx = cachedBorderWidthPx,
            pressProgress = pressProgress,
        )
    }

    fun update() {
        cachedColors = QuickBallTheme.resolveColors(context, settings)
        cachedPillAlpha = settings.getQuickBallPillAlpha()
        cachedBorderWidthPx =
            if (settings.isQuickBallBorderEnabled()) settings.getQuickBallBorderWidth() * density else 0f
        cachedStrokeWidthPx = (settings.getQuickBallPillThickness() * density).coerceAtLeast(1f)
        cachedEdgeOffsetPx = settings.getQuickBallPillEdgeOffset() * density
        cachedPillStyle = QuickBallPillStyle.fromName(settings.getQuickBallPillStyle())
        postInvalidate()
    }

    fun resetTouchState() {
        pressAnimator?.cancel()
        pressAnimator = null
        pressProgress = 0f
        isFlicking = false
        gestureDetector.cleanup()
        invalidate()
    }

    override fun onConfigurationChanged(newConfig: Configuration?) {
        super.onConfigurationChanged(newConfig)
        update()
    }

    override fun onLayout(
        changed: Boolean,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ) {
        super.onLayout(changed, left, top, right, bottom)
        updateGestureExclusion()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX
                startY = event.rawY
                isFlicking = false
                animatePress(pressed = true)
            }

            MotionEvent.ACTION_MOVE -> {
                if (isFlicking) {
                    listener?.onFlickMove(event.rawX, event.rawY)
                    return true
                }

                val dx = event.rawX - startX
                val dy = event.rawY - startY
                val dist = hypot(dx, dy)

                if (dist > touchSlop * 1.25f) {
                    val inwardDx = if (onRight) -dx else dx
                    val isHorizontalInward = inwardDx > touchSlop * 1.0f && inwardDx > abs(dy) * 0.9f
                    if (settings.isQuickBallFlickToSelect() && isHorizontalInward) {
                        isFlicking = true
                        gestureDetector.cleanup()
                        listener?.onFlickStart()
                        listener?.onFlickMove(event.rawX, event.rawY)
                        return true
                    }
                }
            }

            MotionEvent.ACTION_UP -> {
                animatePress(pressed = false)
                if (isFlicking) {
                    isFlicking = false
                    listener?.onFlickEnd()
                    return true
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                animatePress(pressed = false)
                if (isFlicking) {
                    isFlicking = false
                    listener?.onFlickEnd()
                    return true
                }
            }
        }

        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event)
    }

    private fun animatePress(pressed: Boolean) {
        val target = if (pressed) 1f else 0f
        if (pressProgress == target) return
        pressAnimator?.cancel()
        pressAnimator = ValueAnimator.ofFloat(pressProgress, target).apply {
            duration = if (pressed) 110L else 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                pressProgress = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun updateGestureExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val w = width
            val h = height
            if (w > 0 && h > 0) {
                systemGestureExclusionRects = listOf(Rect(0, 0, w, h))
            }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pressAnimator?.cancel()
        pressAnimator = null
        pressProgress = 0f
        isFlicking = false
        gestureDetector.cleanup()
    }
}
