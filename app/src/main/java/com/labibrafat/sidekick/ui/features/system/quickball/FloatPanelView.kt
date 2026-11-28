/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Quick Ball Radial Menus
 * File: FloatPanelView.kt
 * Description: Full-screen overlay displaying the radial shortcut items and connectors fanning out from the ball.
 */

package com.labibrafat.sidekick.ui.features.system.quickball

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.utils.IslandHaptics
import kotlin.math.abs
import com.labibrafat.sidekick.utils.AppIconUtil
import com.labibrafat.sidekick.utils.HapticUtil
import kotlin.math.hypot
import kotlin.math.roundToInt

@SuppressLint("ViewConstructor")
class FloatPanelView(
    context: Context,
    fabX: Int,
    fabY: Int,
    fabSize: Int,
    private val actions: List<Action>,
    private val isOnRight: Boolean,
    private val panelHeight: Int,
    private val onDismiss: () -> Unit,
    private val onDismissFinished: () -> Unit,
    private val onActionClicked: (Action) -> Unit,
    private val onCenterHoldMoveStart: () -> Unit = {},
    private val onCenterDragMove: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    private val onCenterDragEnd: () -> Unit = {},
) : ViewGroup(context) {

    companion object {
        private const val SCREEN_MARGIN_DP = 12f
        private const val ANIMATION_DURATION = 260L
        private const val STAGGER_DELAY = 18L
        private val OVERSHOOT = OvershootInterpolator(0.9f)
        private val HOVER_OVERSHOOT = OvershootInterpolator(2.0f)
        private val DECELERATE = DecelerateInterpolator(1.0f)

        internal fun shouldCancelCenterHold(
            downRawX: Float,
            downRawY: Float,
            moveRawX: Float,
            moveRawY: Float,
            distFromCenter: Float,
            centerRadiusPx: Float,
            slopPx: Float,
            hoveredIndex: Int,
        ): Boolean {
            if (hoveredIndex != -1 || distFromCenter > centerRadiusPx) return true
            return hypot(moveRawX - downRawX, moveRawY - downRawY) > slopPx
        }
    }

    private val settings = SettingsRepository(context)
    private val density = context.resources.displayMetrics.density

    private val buttonSize = (settings.getQuickBallMenuSize() * density).roundToInt()
    private val iconSize = (settings.getQuickBallMenuIconSize() * density).roundToInt()
    private val radius = (settings.getQuickBallMenuRadius() * density).roundToInt()

    private val halfFab = fabSize / 2
    private val fabCenterX = fabX + halfFab
    private val fabCenterY = fabY + halfFab

    private val colors = QuickBallTheme.resolveColors(context, settings)

    private val connectors =
        ConnectorRenderer(
            style = MenuConnectorStyle.fromName(settings.getQuickBallConnectorStyle()),
            color = colors.connectorColor,
            strokeWidth = settings.getQuickBallConnectorWidth() * density,
        )
    private val connectorStart = halfFab + (ConnectorRenderer.INSET_DP * density)

    private var arcRadius = 0f
    private var arcEdgeAngle = 0f
    private var fanShiftY = 0f
    private var ringStart = 0.0
    private var ringSweep = 0.0
    private var curveBends = emptyList<Float>()

    private val itemViews = ArrayList<FrameLayout>(actions.size)
    private val itemOffsets: List<Pair<Float, Float>>
    private var isCollapsing = false
    private var hasDismissed = false
    var isFlickMode: Boolean = false
    private var currentHoveredIndex: Int = -1

    private val holdHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private var downRawX = 0f
    private var downRawY = 0f
    private var latestRawX = 0f
    private var latestRawY = 0f
    private var dragStartRawX = 0f
    private var dragStartRawY = 0f
    private var isCenterHoldPending = false
    private var isCenterHoldActive = false

    private val centerHoldRunnable =
        Runnable {
            if (!isCollapsing && !isFlickMode && isAttachedToWindow && currentHoveredIndex == -1) {
                isCenterHoldPending = false
                isCenterHoldActive = true
                isCollapsing = true
                hasDismissed = true
                dragStartRawX = latestRawX
                dragStartRawY = latestRawY
                clearHover()
                if (settings.isQuickBallHaptic()) {
                    IslandHaptics.thresholdReached(context)
                }
                itemViews.forEachIndexed { index, itemView ->
                    val (offsetX, offsetY) = itemOffsets[index]
                    itemView.animate()
                        .translationX(-offsetX)
                        .translationY(-offsetY)
                        .scaleX(0f)
                        .scaleY(0f)
                        .alpha(0f)
                        .setDuration(130L)
                        .setInterpolator(DECELERATE)
                        .setUpdateListener { invalidate() }
                        .start()
                }
                onCenterHoldMoveStart()
            }
        }

    init {
        clipChildren = false
        clipToPadding = false

        itemOffsets = computeFanningOffsets()
        FanLayout.angleRange(itemOffsets).let { (start, sweep) ->
            ringStart = start
            ringSweep = sweep
        }
        curveBends = FanLayout.curveBends(itemOffsets)

        createChildViews()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val hovered = findHoveredItemIndex(event.x, event.y)
                val distFromCenter = hypot(event.x - fabCenterX, event.y - fabCenterY)
                if (hovered == -1 && !isFlickMode && !isCollapsing && distFromCenter <= halfFab * 1.15f &&
                    settings.isQuickBallHoldToMoveEnabled() && !settings.isQuickBallLockPosition()
                ) {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    latestRawX = event.rawX
                    latestRawY = event.rawY
                    isCenterHoldPending = true
                    isCenterHoldActive = false
                    holdHandler.removeCallbacks(centerHoldRunnable)
                    val holdDelay = settings.getQuickBallHoldToMoveDuration().coerceIn(200L, 1200L)
                    holdHandler.postDelayed(centerHoldRunnable, holdDelay)
                }

                if (hovered != -1) {
                    updateHover(event.x, event.y)
                } else {
                    clearHover()
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isCenterHoldActive) {
                    onCenterDragMove(event.rawX - dragStartRawX, event.rawY - dragStartRawY)
                    return true
                }
                val hovered = findHoveredItemIndex(event.x, event.y)
                if (isCenterHoldPending) {
                    val distFromCenter = hypot(event.x - fabCenterX, event.y - fabCenterY)
                    val cancelHold = shouldCancelCenterHold(
                        downRawX = downRawX,
                        downRawY = downRawY,
                        moveRawX = event.rawX,
                        moveRawY = event.rawY,
                        distFromCenter = distFromCenter,
                        centerRadiusPx = halfFab * 1.15f,
                        slopPx = maxOf(touchSlop * 1.5f, halfFab * 0.5f),
                        hoveredIndex = hovered,
                    )
                    if (cancelHold) {
                        isCenterHoldPending = false
                        holdHandler.removeCallbacks(centerHoldRunnable)
                    } else {
                        // Track latest raw position for smooth drag start without moving the slop anchor.
                        latestRawX = event.rawX
                        latestRawY = event.rawY
                    }
                }

                if (hovered != -1) {
                    updateHover(event.x, event.y)
                } else if (!isFlickMode) {
                    clearHover()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                holdHandler.removeCallbacks(centerHoldRunnable)
                isCenterHoldPending = false
                if (isCenterHoldActive) {
                    isCenterHoldActive = false
                    onCenterDragEnd()
                    return true
                }
                if (!handleRelease()) {
                    onDismiss()
                }
                return true
            }
            MotionEvent.ACTION_OUTSIDE -> {
                if (isCenterHoldActive) return true
                holdHandler.removeCallbacks(centerHoldRunnable)
                isCenterHoldPending = false
                clearHover()
                onDismiss()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                holdHandler.removeCallbacks(centerHoldRunnable)
                isCenterHoldPending = false
                if (isCenterHoldActive) {
                    isCenterHoldActive = false
                    onCenterDragEnd()
                    return true
                }
                clearHover()
                onDismiss()
                return true
            }
            else -> return super.onTouchEvent(event)
        }
    }

    fun findHoveredItemIndex(touchX: Float, touchY: Float): Int {
        val dx = touchX - fabCenterX
        val dy = touchY - fabCenterY
        val distFromCenter = hypot(dx, dy)

        // Center deadzone: floating ball area
        if (distFromCenter < halfFab * 0.95f) {
            return -1
        }

        // 1. Direct proximity to any button
        var closestIndex = -1
        var closestDist = Float.MAX_VALUE
        val hitRadius = buttonSize * 1.25f

        for (i in itemOffsets.indices) {
            val (offsetX, offsetY) = itemOffsets[i]
            val cx = fabCenterX + offsetX
            val cy = fabCenterY + offsetY
            val dist = hypot(touchX - cx, touchY - cy)
            if (dist <= hitRadius && dist < closestDist) {
                closestDist = dist
                closestIndex = i
            }
        }

        if (closestIndex != -1) {
            return closestIndex
        }

        // 2. Sector / Angular matching: ONLY during active flick gestures and within radial envelope
        if (isFlickMode && distFromCenter >= radius * 0.45f && distFromCenter <= radius * 1.65f && itemOffsets.isNotEmpty()) {
            val touchAngle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
            var bestSectorIndex = -1
            var minAngleDiff = Float.MAX_VALUE

            for (i in itemOffsets.indices) {
                val (offsetX, offsetY) = itemOffsets[i]
                val itemAngle = Math.toDegrees(kotlin.math.atan2(offsetY.toDouble(), offsetX.toDouble())).toFloat()
                var angleDiff = abs(touchAngle - itemAngle)
                if (angleDiff > 180f) {
                    angleDiff = 360f - angleDiff
                }

                if (angleDiff < minAngleDiff) {
                    minAngleDiff = angleDiff
                    bestSectorIndex = i
                }
            }

            if (minAngleDiff <= 35f) {
                return bestSectorIndex
            }
        }

        return -1
    }

    fun updateHover(touchX: Float, touchY: Float): Int {
        val newHovered = findHoveredItemIndex(touchX, touchY)
        if (newHovered != currentHoveredIndex) {
            if (currentHoveredIndex in itemViews.indices) {
                itemViews[currentHoveredIndex].animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(140L)
                    .setInterpolator(DECELERATE)
                    .start()
            }
            if (newHovered in itemViews.indices) {
                itemViews[newHovered].animate()
                    .scaleX(1.24f)
                    .scaleY(1.24f)
                    .setDuration(170L)
                    .setInterpolator(HOVER_OVERSHOOT)
                    .start()
                if (settings.isQuickBallHaptic()) {
                    IslandHaptics.dragStep(context)
                }
            }
            currentHoveredIndex = newHovered
        }
        return currentHoveredIndex
    }

    fun clearHover() {
        if (currentHoveredIndex in itemViews.indices) {
            itemViews[currentHoveredIndex].animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(140L)
                .setInterpolator(DECELERATE)
                .start()
        }
        currentHoveredIndex = -1
    }

    fun handleRelease(): Boolean {
        val selectedIndex = currentHoveredIndex
        clearHover()
        if (selectedIndex in actions.indices) {
            onActionClicked(actions[selectedIndex])
            return true
        }
        return false
    }

    private fun createChildViews() {
        val buttonBg = colors.surfaceColor
        val iconColor = colors.contentColor
        val borderColor = colors.borderColor
        val isBorderEnabled = settings.isQuickBallBorderEnabled()
        val borderWidthPx = if (isBorderEnabled) (settings.getQuickBallBorderWidth() * density).roundToInt() else 0

        val shortcutStyle = QuickBallShortcutStyle.fromName(settings.getQuickBallShortcutStyle())
        val iconPack = QuickBallIconPack.fromName(settings.getQuickBallIconPack())

        actions.forEachIndexed { index, action ->
            val isApp = action is Action.OpenApp && action.packageName.isNotBlank()
            val itemView =
                FrameLayout(context).apply {
                    elevation = 4f * density
                    outlineProvider = ViewOutlineProvider.BACKGROUND
                    clipToOutline = true

                    val itemBg = if (isApp && shortcutStyle == QuickBallShortcutStyle.FULL_BLEED) {
                        GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(Color.TRANSPARENT)
                        }
                    } else {
                        GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(buttonBg)
                            if (borderWidthPx > 0) {
                                setStroke(borderWidthPx, borderColor)
                            }
                        }
                    }
                    background = itemBg

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        foreground =
                            RippleDrawable(
                                ColorStateList.valueOf(Color.argb(50, 255, 255, 255)),
                                null,
                                itemBg,
                            )
                    }

                    val imageView =
                        ImageView(context).apply {
                            if (isApp) {
                                val pkg = (action as Action.OpenApp).packageName
                                try {
                                    if (shortcutStyle == QuickBallShortcutStyle.MONOCHROME) {
                                        val monoBmp = AppIconUtil.monochromeAppIcon(context, pkg)
                                        if (monoBmp != null) {
                                            setImageBitmap(monoBmp)
                                            setColorFilter(iconColor)
                                        } else {
                                            val rawIcon = context.packageManager.getApplicationIcon(pkg)
                                            val monoDrawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                (rawIcon as? AdaptiveIconDrawable)?.monochrome?.mutate()
                                            } else null
                                            if (monoDrawable != null) {
                                                monoDrawable.setTint(iconColor)
                                                setImageDrawable(monoDrawable)
                                            } else {
                                                setImageDrawable(rawIcon)
                                                val matrix = ColorMatrix().apply { setSaturation(0f) }
                                                colorFilter = ColorMatrixColorFilter(matrix)
                                            }
                                        }
                                    } else {
                                        setImageDrawable(context.packageManager.getApplicationIcon(pkg))
                                    }
                                } catch (_: Exception) {
                                    val iconRes = QuickBallIconResolver.resolveIcon(action, iconPack)
                                    setImageResource(iconRes)
                                    setColorFilter(iconColor)
                                }
                            } else {
                                val iconRes = QuickBallIconResolver.resolveIcon(action, iconPack)
                                setImageResource(iconRes)
                                setColorFilter(iconColor)
                            }
                        }

                    val imageParams = if (isApp && shortcutStyle == QuickBallShortcutStyle.FULL_BLEED) {
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER,
                        ).apply {
                            val pad = (2 * density).roundToInt()
                            setMargins(pad, pad, pad, pad)
                        }
                    } else {
                        FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
                    }

                    addView(imageView, imageParams)

                    setOnClickListener {
                        if (!isCollapsing) {
                            clearHover()
                            onActionClicked(action)
                        }
                    }
                }

            val (offsetX, offsetY) = itemOffsets[index]
            itemView.translationX = -offsetX
            itemView.translationY = -offsetY
            itemView.scaleX = 0f
            itemView.scaleY = 0f
            itemView.alpha = 0f

            addView(itemView, LayoutParams(buttonSize, buttonSize))
            itemViews.add(itemView)
        }
    }

    private fun computeFanningOffsets(): List<Pair<Float, Float>> {
        val margin = SCREEN_MARGIN_DP * density

        val layout =
            FanLayout.compute(
                count = actions.size,
                buttonSize = buttonSize.toFloat(),
                radius = radius.toFloat(),
                halfFab = halfFab.toFloat(),
                density = density,
                maxHalfSpan = if (panelHeight > 0) (panelHeight - buttonSize) / 2f - margin else Float.MAX_VALUE,
            )

        val offsets =
            layout.offsets.map { (offsetX, offsetY) ->
                Pair(if (isOnRight) offsetX else -offsetX, offsetY)
            }

        val minOffsetY = offsets.minOfOrNull { it.second } ?: 0f
        val maxOffsetY = offsets.maxOfOrNull { it.second } ?: 0f
        fanShiftY = getScreenFitShift(minOffsetY, maxOffsetY)

        arcEdgeAngle = layout.arcEdgeAngle
        arcRadius = layout.arcRadius

        return offsets.map { (offsetX, offsetY) -> Pair(offsetX, offsetY + fanShiftY) }
    }

    private fun getScreenFitShift(
        minOffsetY: Float,
        maxOffsetY: Float,
    ): Float {
        if (panelHeight <= 0) return 0f
        val margin = 8f * density
        val halfButton = buttonSize / 2f
        val top = fabCenterY + minOffsetY - halfButton
        val bottom = fabCenterY + maxOffsetY + halfButton

        return when {
            top < margin -> margin - top
            bottom > panelHeight - margin -> panelHeight - margin - bottom
            else -> 0f
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        when (connectors.style) {
            MenuConnectorStyle.NONE -> Unit
            MenuConnectorStyle.ARC -> drawArcConnectors(canvas)
            else -> drawRadialConnectors(canvas)
        }
        super.dispatchDraw(canvas)
    }

    private fun drawRadialConnectors(canvas: Canvas) {
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY.toFloat()

        if (connectors.hasRing) {
            connectors.drawRing(
                canvas,
                centerX,
                centerY,
                connectorStart,
                ringStart,
                ringSweep,
                groupOpacity(),
            )
        }

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]
            val deltaX = offsetX + itemView.translationX
            val deltaY = offsetY + itemView.translationY
            val distance = hypot(deltaX, deltaY)
            if (distance <= 0f) return@forEachIndexed

            connectors.drawConnector(
                canvas = canvas,
                centerX = centerX,
                centerY = centerY,
                directionX = deltaX / distance,
                directionY = deltaY / distance,
                start = connectorStart,
                end = distance - buttonSize / 2f * itemView.scaleX,
                opacity = itemView.alpha,
                bend = curveBends.getOrElse(index) { 0f },
            )
        }
    }

    private fun drawArcConnectors(canvas: Canvas) {
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY + fanShiftY

        val startAngle = if (isOnRight) 180f - arcEdgeAngle else 270f
        connectors.drawRing(
            canvas,
            centerX,
            centerY,
            arcRadius,
            Math.toRadians(startAngle.toDouble()),
            Math.toRadians(90.0 + arcEdgeAngle),
            groupOpacity(),
        )

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]
            val restX = offsetX
            val restY = offsetY - fanShiftY
            val restDistance = hypot(restX, restY)
            if (restDistance <= 0f) return@forEachIndexed

            val distance = hypot(restX + itemView.translationX, restY + itemView.translationY)

            connectors.drawConnector(
                canvas = canvas,
                centerX = centerX,
                centerY = centerY,
                directionX = restX / restDistance,
                directionY = restY / restDistance,
                start = arcRadius,
                end = distance - buttonSize / 2f * itemView.scaleX,
                opacity = itemView.alpha,
            )
        }
    }

    private fun groupOpacity(): Float {
        val minAlpha = itemViews.minOfOrNull { it.alpha } ?: 1f
        return (if (isCollapsing) minAlpha * 2f - 1f else minAlpha).coerceIn(0f, 1f)
    }

    fun animateExpand(isFast: Boolean = false) {
        isCollapsing = false
        hasDismissed = false
        isFlickMode = isFast

        val duration = if (isFast) 140L else ANIMATION_DURATION
        val stagger = if (isFast) 0L else STAGGER_DELAY
        val interpolator = if (isFast) DECELERATE else OVERSHOOT

        val lastIndex = itemViews.size - 1
        itemViews.forEachIndexed { index, itemView ->
            itemView.animate()
                .translationX(0f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(duration)
                .setStartDelay((lastIndex - index) * stagger)
                .setInterpolator(interpolator)
                .setUpdateListener { invalidate() }
                .start()
        }
    }

    fun animateCollapse() {
        if (isCollapsing) return
        isCollapsing = true

        if (itemViews.isEmpty()) {
            if (!hasDismissed) {
                hasDismissed = true
                onDismissFinished()
            }
            return
        }

        val lastIndex = itemViews.size - 1
        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]
            val animator =
                itemView.animate()
                    .translationX(-offsetX)
                    .translationY(-offsetY)
                    .scaleX(0f)
                    .scaleY(0f)
                    .alpha(0f)
                    .setDuration(ANIMATION_DURATION)
                    .setStartDelay((lastIndex - index) * STAGGER_DELAY)
                    .setInterpolator(DECELERATE)
                    .setUpdateListener { invalidate() }

            if (index == 0) {
                animator.withEndAction {
                    if (!hasDismissed) {
                        hasDismissed = true
                        onDismissFinished()
                    }
                }
            }
            animator.start()
        }
    }

    override fun onMeasure(
        widthMeasureSpec: Int,
        heightMeasureSpec: Int,
    ) {
        measureChildren(widthMeasureSpec, heightMeasureSpec)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onLayout(
        changed: Boolean,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ) {
        itemViews.forEachIndexed { index, child ->
            val (offsetX, offsetY) = itemOffsets[index]
            val centerX = (fabCenterX + offsetX).toInt()
            val centerY = (fabCenterY + offsetY).toInt()
            val halfWidth = child.measuredWidth / 2
            val halfHeight = child.measuredHeight / 2
            child.layout(centerX - halfWidth, centerY - halfHeight, centerX + halfWidth, centerY + halfHeight)
        }
        updateGestureExclusion()
    }

    fun updateGestureExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val exclusionTop = (fabCenterY - 100 * density).roundToInt().coerceAtLeast(0)
            val exclusionBottom = (fabCenterY + 100 * density).roundToInt().coerceAtMost(height)
            val edgeWidth = (64f * density).roundToInt()
            val exclusionLeft = if (isOnRight) (width - edgeWidth).coerceAtLeast(0) else 0
            val exclusionRight = if (isOnRight) width else edgeWidth
            if (exclusionBottom > exclusionTop && exclusionRight > exclusionLeft) {
                systemGestureExclusionRects = listOf(Rect(exclusionLeft, exclusionTop, exclusionRight, exclusionBottom))
            }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        holdHandler.removeCallbacks(centerHoldRunnable)
        isCenterHoldPending = false
        isCenterHoldActive = false
        itemViews.forEach { it.animate().cancel() }
    }
}
