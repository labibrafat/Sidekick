// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.utils.QuickBallHaptics
import kotlin.math.abs
import kotlin.math.hypot

class FloatTouchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val settings = SettingsRepository(context)
    private val density = context.resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())

    private val imageView =
        ImageView(context).apply {
            setImageResource(R.drawable.ic_menu_open)
        }

    var isExpanded: Boolean = false
        private set

    var onRight: Boolean = true

    var listener: GestureListener? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    private var startX = 0f
    private var startY = 0f
    private var latestRawX = 0f
    private var latestRawY = 0f
    private var dragAnchorX = 0f
    private var dragAnchorY = 0f
    private var isDragging = false
    private var isFlicking = false
    private var isMoveMode = false

    private val holdToMoveRunnable =
        Runnable {
            if (!isExpanded && !isFlicking) {
                isMoveMode = true
                dragAnchorX = latestRawX
                dragAnchorY = latestRawY
                if (settings.isQuickBallHaptic()) {
                    QuickBallHaptics.thresholdReached(context)
                }
                imageView.animate().scaleX(1.28f).scaleY(1.28f).setDuration(180L).start()
                animate().scaleX(0.92f).scaleY(0.92f).alpha(0.9f).setDuration(180L).start()
            }
        }

    init {
        addView(imageView)
        updateAppearance()
    }

    fun updateAppearance() {
        val colors = QuickBallTheme.resolveColors(context, settings)
        val style = QuickBallBallStyle.fromName(settings.getQuickBallBallStyle())
        val isBorderEnabled = settings.isQuickBallBorderEnabled()
        val borderWidthPx = if (isBorderEnabled) settings.getQuickBallBorderWidth() * density else 0f
        val ballIconColor = QuickBallTheme.resolveBallIconColor(colors, style)

        background = BallBadgeDrawable(
            style = style,
            colors = colors,
            borderWidthPx = borderWidthPx,
            density = density,
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val maskScale = if (style == QuickBallBallStyle.MINIMAL) 0.72f else 1f
            foreground = createOverlayRippleForeground(shapeKindForBallStyle(style), maskScale)
        }

        imageView.setColorFilter(ballIconColor)

        val ballSizeDp = settings.getQuickBallSize()
        val iconSizePx = ballIconSizePx(ballSizeDp, style, density)
        imageView.layoutParams = LayoutParams(iconSizePx, iconSizePx, Gravity.CENTER)
    }

    fun resetTouchState() {
        handler.removeCallbacks(holdToMoveRunnable)
        isDragging = false
        isFlicking = false
        isMoveMode = false
        imageView.animate().cancel()
        imageView.scaleX = 1f
        imageView.scaleY = 1f
        animate().cancel()
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
    }

    fun setExpanded(
        expanded: Boolean,
        animate: Boolean = true,
    ) {
        this.isExpanded = expanded
        val targetRotation = if (expanded) 180f else 0f
        val drawableRes = if (expanded) R.drawable.ic_menu_close else R.drawable.ic_menu_open

        if (animate) {
            if (expanded) {
                imageView.setImageResource(R.drawable.ic_menu_close)
            }
            imageView.animate()
                .rotation(targetRotation)
                .setDuration(260L)
                .withEndAction {
                    if (!expanded) {
                        imageView.setImageResource(R.drawable.ic_menu_open)
                    }
                }
                .start()
        } else {
            imageView.animate().cancel()
            imageView.rotation = targetRotation
            imageView.setImageResource(drawableRes)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isExpanded && !isFlicking) {
            if (event.actionMasked == MotionEvent.ACTION_UP) {
                if (settings.isQuickBallHaptic()) {
                    QuickBallHaptics.dragStep(context)
                }
                listener?.onSingleTap()
            }
            return true
        }

        return handleTouchGesture(event)
    }

    private fun handleTouchGesture(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (settings.isQuickBallHaptic()) {
                    QuickBallHaptics.touchDown(context)
                }
                listener?.onTouchDown()
                startX = event.rawX
                startY = event.rawY
                latestRawX = event.rawX
                latestRawY = event.rawY
                isDragging = false
                isFlicking = false
                isMoveMode = false

                handler.removeCallbacks(holdToMoveRunnable)
                if (settings.isQuickBallHoldToMoveEnabled() && !settings.isQuickBallLockPosition()) {
                    val delay = settings.getQuickBallHoldToMoveDuration().coerceIn(200L, 1200L)
                    handler.postDelayed(holdToMoveRunnable, delay)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                latestRawX = event.rawX
                latestRawY = event.rawY
                if (isMoveMode) {
                    val dx = event.rawX - dragAnchorX
                    val dy = event.rawY - dragAnchorY
                    if (!isDragging && hypot(dx, dy) > touchSlop * 0.5f) {
                        isDragging = true
                    }
                    if (isDragging) {
                        listener?.onDragMove(dx, dy)
                    }
                    return true
                }

                if (isFlicking) {
                    listener?.onFlickMove(event.rawX, event.rawY)
                    return true
                }

                val dx = event.rawX - startX
                val dy = event.rawY - startY
                val dist = hypot(dx, dy)

                val holdEnabled = settings.isQuickBallHoldToMoveEnabled() && !settings.isQuickBallLockPosition()
                val engageDist = if (holdEnabled) maxOf(touchSlop * 1.4f, width * 0.28f) else touchSlop

                if (dist > engageDist) {
                    handler.removeCallbacks(holdToMoveRunnable)
                    val isInward = if (onRight) {
                        dx < -engageDist * 0.45f && abs(dx) > abs(dy) * 0.65f
                    } else {
                        dx > engageDist * 0.45f && abs(dx) > abs(dy) * 0.65f
                    }

                    if (settings.isQuickBallFlickToSelect() && isInward) {
                        isFlicking = true
                        listener?.onFlickStart()
                        listener?.onFlickMove(event.rawX, event.rawY)
                        return true
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(holdToMoveRunnable)

                if (isMoveMode) {
                    imageView.animate().scaleX(1f).scaleY(1f).setDuration(160L).start()
                    animate().scaleX(1f).scaleY(1f).alpha(1.0f).setDuration(160L).start()
                    isMoveMode = false
                    if (isDragging) {
                        isDragging = false
                        listener?.onDragEnd()
                    } else {
                        listener?.onTouchCancel()
                    }
                    return true
                }

                if (isFlicking) {
                    isFlicking = false
                    listener?.onFlickEnd()
                    return true
                }

                if (isDragging) {
                    isDragging = false
                    listener?.onDragEnd()
                    return true
                }

                val dist = hypot(event.rawX - startX, event.rawY - startY)
                if (dist <= touchSlop * 1.5f) {
                    listener?.onSingleTap()
                } else {
                    listener?.onTouchCancel()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(holdToMoveRunnable)
                if (isMoveMode) {
                    imageView.animate().scaleX(1f).scaleY(1f).setDuration(160L).start()
                    animate().scaleX(1f).scaleY(1f).alpha(1.0f).setDuration(160L).start()
                    isMoveMode = false
                }
                if (isFlicking) {
                    isFlicking = false
                    listener?.onFlickEnd()
                }
                if (isDragging) {
                    isDragging = false
                    listener?.onDragEnd()
                }
                listener?.onTouchCancel()
                return true
            }

            else -> return super.onTouchEvent(event)
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        updateGestureExclusion()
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
        handler.removeCallbacksAndMessages(null)
    }
}
