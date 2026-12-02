// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Outline
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.utils.AppIconUtil
import com.labibrafat.sidekick.utils.QuickBallHaptics
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
    private var connectorAnimator: ValueAnimator? = null

    private fun startConnectorRedrawPulse(durationMs: Long) {
        connectorAnimator?.cancel()
        connectorAnimator =
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = durationMs.coerceAtLeast(1L)
                addUpdateListener { invalidate() }
                start()
            }
    }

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
                    QuickBallHaptics.thresholdReached(context)
                }
                itemViews.forEachIndexed { index, itemView ->
                    val (offsetX, offsetY) = itemOffsets[index]
                    itemView.animate()
                        .setStartDelay(0L)
                        .translationX(-offsetX)
                        .translationY(-offsetY)
                        .scaleX(0f)
                        .scaleY(0f)
                        .alpha(0f)
                        .setDuration(130L)
                        .setInterpolator(DECELERATE)
                        .setUpdateListener(null)
                        .start()
                }
                startConnectorRedrawPulse(130L)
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

        if (distFromCenter < halfFab * 1.02f) {
            return -1
        }

        // 1. Direct proximity using live animated item center so fast taps during expand land cleanly.
        var closestIndex = -1
        var closestDist = Float.MAX_VALUE
        val hitRadius = buttonSize * 1.15f

        for (i in itemOffsets.indices) {
            val (offsetX, offsetY) = itemOffsets[i]
            val itemView = itemViews.getOrNull(i)
            val cx = fabCenterX + offsetX + (itemView?.translationX ?: 0f)
            val cy = fabCenterY + offsetY + (itemView?.translationY ?: 0f)
            val dist = hypot(touchX - cx, touchY - cy)
            if (dist <= hitRadius && dist < closestDist) {
                closestDist = dist
                closestIndex = i
            }
        }

        if (closestIndex != -1) {
            return closestIndex
        }

        // 2. Angular sector matching during active flick gestures across both inner and outer rings.
        if (isFlickMode && itemOffsets.isNotEmpty()) {
            val minOffsetDist = (itemOffsets.minOf { hypot(it.first, it.second) } - buttonSize * 0.55f)
                .coerceAtLeast(halfFab * 1.05f)
            val maxOffsetDist = itemOffsets.maxOf { hypot(it.first, it.second) } + buttonSize * 0.75f
            if (distFromCenter >= minOffsetDist && distFromCenter <= maxOffsetDist) {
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
        }

        return -1
    }

    fun updateHover(touchX: Float, touchY: Float): Int {
        val newHovered = findHoveredItemIndex(touchX, touchY)
        if (newHovered != currentHoveredIndex) {
            if (currentHoveredIndex in itemViews.indices) {
                itemViews[currentHoveredIndex].animate()
                    .setStartDelay(0L)
                    .translationX(0f)
                    .translationY(0f)
                    .alpha(1f)
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(140L)
                    .setInterpolator(DECELERATE)
                    .start()
            }
            if (newHovered in itemViews.indices) {
                itemViews[newHovered].animate()
                    .setStartDelay(0L)
                    .translationX(0f)
                    .translationY(0f)
                    .alpha(1f)
                    .scaleX(1.24f)
                    .scaleY(1.24f)
                    .setDuration(170L)
                    .setInterpolator(HOVER_OVERSHOOT)
                    .start()
                if (settings.isQuickBallHaptic()) {
                    QuickBallHaptics.dragStep(context)
                }
            }
            currentHoveredIndex = newHovered
        }
        return currentHoveredIndex
    }

    fun clearHover() {
        if (currentHoveredIndex in itemViews.indices) {
            itemViews[currentHoveredIndex].animate()
                .setStartDelay(0L)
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
        val iconColor =
            when (QuickBallShortcutStyle.fromName(settings.getQuickBallShortcutStyle())) {
                QuickBallShortcutStyle.SOLID_ACCENT -> QuickBallTheme.contrastingOnColor(colors.accentColor)
                QuickBallShortcutStyle.FLOATING_ICON -> colors.accentColor
                else -> colors.contentColor
            }
        val borderWidthPx = if (settings.isQuickBallBorderEnabled()) settings.getQuickBallBorderWidth() * density else 0f

        val shortcutStyle = QuickBallShortcutStyle.fromName(settings.getQuickBallShortcutStyle())
        val iconPack = QuickBallIconPack.fromName(settings.getQuickBallIconPack())
        val shapeKind = shapeKindForShortcutStyle(shortcutStyle)
        val shouldClipToOutline = shapeKind == OverlayShapeKind.CIRCLE || shapeKind == OverlayShapeKind.SQUIRCLE

        actions.forEachIndexed { index, action ->
            val appAction = action as? Action.OpenApp
            val isApp = appAction != null && appAction.packageName.isNotBlank()
            val isAppFullBleed =
                isApp && (shortcutStyle == QuickBallShortcutStyle.FULL_BLEED || shortcutStyle == QuickBallShortcutStyle.SQUIRCLE_TILES)
            val itemView =
                createItemContainer(shortcutStyle, borderWidthPx).apply {
                    elevation = if (shortcutStyle == QuickBallShortcutStyle.FLOATING_ICON) 0f else 4f * density
                    outlineProvider = ViewOutlineProvider.BACKGROUND
                    clipToOutline = shouldClipToOutline

                    background = ShortcutBadgeDrawable(
                        style = shortcutStyle,
                        colors = colors,
                        borderWidthPx = borderWidthPx,
                        density = density,
                        isAppFullBleed = isAppFullBleed,
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        foreground = createOverlayRippleForeground(shapeKind)
                    }

                    val imageView =
                        ImageView(context).apply {
                            if (appAction != null && appAction.packageName.isNotBlank()) {
                                val pkg = appAction.packageName
                                try {
                                    if (shortcutStyle == QuickBallShortcutStyle.MONOCHROME) {
                                        val monoBmp = AppIconUtil.monochromeAppIcon(context, pkg)
                                        if (monoBmp != null) {
                                            setImageBitmap(monoBmp)
                                            setColorFilter(iconColor)
                                        } else {
                                            setImageDrawable(context.packageManager.getApplicationIcon(pkg))
                                            val matrix = ColorMatrix().apply { setSaturation(0f) }
                                            colorFilter = ColorMatrixColorFilter(matrix)
                                            outlineProvider = object : ViewOutlineProvider() {
                                                override fun getOutline(view: View, outline: Outline) {
                                                    outline.setOval(0, 0, view.width, view.height)
                                                }
                                            }
                                            clipToOutline = true
                                        }
                                    } else {
                                        setImageDrawable(context.packageManager.getApplicationIcon(pkg))
                                        if (isAppFullBleed) {
                                            outlineProvider = object : ViewOutlineProvider() {
                                                override fun getOutline(view: View, outline: Outline) {
                                                    if (shortcutStyle == QuickBallShortcutStyle.SQUIRCLE_TILES) {
                                                        val rad = min(view.width, view.height) * 0.28f
                                                        outline.setRoundRect(0, 0, view.width, view.height, rad)
                                                    } else {
                                                        outline.setOval(0, 0, view.width, view.height)
                                                    }
                                                }
                                            }
                                            clipToOutline = true
                                        }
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

                    val imageParams = if (isAppFullBleed) {
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER,
                        ).apply {
                            val pad = ((if (shortcutStyle == QuickBallShortcutStyle.SQUIRCLE_TILES) 4f else 2f) * density).roundToInt()
                            setMargins(pad, pad, pad, pad)
                        }
                    } else {
                        val effectiveIconPx =
                            when (shortcutStyle) {
                                QuickBallShortcutStyle.FLOATING_ICON -> (iconSize * 1.15f).roundToInt()
                                QuickBallShortcutStyle.DIAMOND_TILES ->
                                    min((iconSize * 0.88f).roundToInt(), (buttonSize * 0.56f).roundToInt())
                                else -> iconSize
                            }
                        FrameLayout.LayoutParams(effectiveIconPx, effectiveIconPx, Gravity.CENTER)
                    }

                    addView(imageView, imageParams)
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

    private fun createItemContainer(
        shortcutStyle: QuickBallShortcutStyle,
        borderWidthPx: Float,
    ): FrameLayout {
        if (shortcutStyle != QuickBallShortcutStyle.DIAMOND_TILES) {
            return FrameLayout(context)
        }
        return object : FrameLayout(context) {
            private val clipPath = Path()

            override fun dispatchDraw(canvas: Canvas) {
                val minDim = min(width, height).toFloat()
                if (minDim > 0f) {
                    val strokeW = maxOf(borderWidthPx, 1.4f * density)
                    val polyR = (minDim / 2f * 0.96f - strokeW / 2f).coerceAtLeast(1f)
                    buildRoundedPolygonPath(
                        clipPath,
                        width / 2f,
                        height / 2f,
                        polyR,
                        sides = 4,
                        startAngleDeg = -90f,
                        cornerRadiusRatio = 0.22f,
                    )
                    val save = canvas.save()
                    canvas.clipPath(clipPath)
                    super.dispatchDraw(canvas)
                    canvas.restoreToCount(save)
                } else {
                    super.dispatchDraw(canvas)
                }
            }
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
            MenuConnectorStyle.ORBIT_RINGS -> drawOrbitConnectors(canvas)
            MenuConnectorStyle.WEB_CONSTELLATION -> {
                drawRadialConnectors(canvas)
                drawConstellationChords(canvas)
            }
            else -> drawRadialConnectors(canvas)
        }
        super.dispatchDraw(canvas)
    }

    private fun drawOrbitConnectors(canvas: Canvas) {
        val (innerR, outerR) = FanLayout.orbitRadii(
            offsets = itemOffsets,
            unit = 1f,
            connectorStart = connectorStart,
            halfButton = buttonSize / 2f,
            pxPerDp = density,
        ) ?: run {
            drawRadialConnectors(canvas)
            return
        }
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY.toFloat()

        connectors.drawOrbitRings(
            canvas = canvas,
            centerX = centerX,
            centerY = centerY,
            innerRadius = innerR,
            outerRadius = outerR,
            startAngleRad = ringStart,
            sweepAngleRad = ringSweep,
            opacity = groupOpacity(),
        )

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]
            val deltaX = offsetX + itemView.translationX
            val deltaY = offsetY + itemView.translationY
            val distance = hypot(deltaX, deltaY)
            if (distance <= outerR) return@forEachIndexed
            val ux = deltaX / distance
            val uy = deltaY / distance

            if (innerR > connectorStart + 1f) {
                connectors.drawConnector(
                    canvas = canvas,
                    centerX = centerX,
                    centerY = centerY,
                    directionX = ux,
                    directionY = uy,
                    start = connectorStart,
                    end = innerR,
                    opacity = itemView.alpha,
                )
            }
            connectors.drawConnector(
                canvas = canvas,
                centerX = centerX,
                centerY = centerY,
                directionX = ux,
                directionY = uy,
                start = outerR,
                end = distance - buttonSize / 2f * itemView.scaleX,
                opacity = itemView.alpha,
            )
        }
    }

    private fun drawConstellationChords(canvas: Canvas) {
        if (itemViews.size < 2) return
        val halfBtn = buttonSize / 2f
        for (i in 0 until itemViews.size - 1) {
            val v1 = itemViews[i]
            val v2 = itemViews[i + 1]
            val (ox1, oy1) = itemOffsets[i]
            val (ox2, oy2) = itemOffsets[i + 1]
            connectors.drawTrimmedConstellationEdge(
                canvas = canvas,
                cx1 = fabCenterX + ox1 + v1.translationX,
                cy1 = fabCenterY + oy1 + v1.translationY,
                cx2 = fabCenterX + ox2 + v2.translationX,
                cy2 = fabCenterY + oy2 + v2.translationY,
                trim1 = halfBtn * v1.scaleX,
                trim2 = halfBtn * v2.scaleX,
                opacity = minOf(v1.alpha, v2.alpha),
            )
        }
    }

    private fun drawRadialConnectors(canvas: Canvas) {
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY.toFloat()

        if (connectors.hasRing && itemViews.size >= 2) {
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
        if (itemOffsets.size <= 1 || arcEdgeAngle <= 0f) {
            drawRadialConnectors(canvas)
            return
        }
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY.toFloat()

        val midAngle = FanLayout.middleAngle(itemOffsets)
        val opacity = groupOpacity()
        if (arcRadius > connectorStart + 1f) {
            connectors.drawConnector(
                canvas = canvas,
                centerX = centerX,
                centerY = centerY,
                directionX = cos(midAngle).toFloat(),
                directionY = sin(midAngle).toFloat(),
                start = connectorStart,
                end = arcRadius,
                opacity = opacity,
            )
        }

        val startDeg = Math.toDegrees(midAngle).toFloat() - arcEdgeAngle
        connectors.drawRing(
            canvas,
            centerX,
            centerY,
            arcRadius,
            Math.toRadians(startDeg.toDouble()),
            Math.toRadians(2.0 * arcEdgeAngle),
            opacity,
        )

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]
            val restX = offsetX + itemView.translationX
            val restY = offsetY + itemView.translationY
            val distance = hypot(restX, restY)
            if (distance <= arcRadius) return@forEachIndexed

            connectors.drawConnector(
                canvas = canvas,
                centerX = centerX,
                centerY = centerY,
                directionX = restX / distance,
                directionY = restY / distance,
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
                .setUpdateListener(null)
                .start()
        }
        startConnectorRedrawPulse(duration + maxOf(0, lastIndex) * stagger + 32L)
    }

    fun animateCollapse() {
        if (isCollapsing) return
        isCollapsing = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = emptyList()
        }

        if (itemViews.isEmpty()) {
            connectorAnimator?.cancel()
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
                    .setStartDelay((lastIndex - index) * STAGGER_DELAY)
                    .translationX(-offsetX)
                    .translationY(-offsetY)
                    .scaleX(0f)
                    .scaleY(0f)
                    .alpha(0f)
                    .setDuration(ANIMATION_DURATION)
                    .setInterpolator(DECELERATE)
                    .setUpdateListener(null)

            if (index == 0) {
                animator.withEndAction {
                    connectorAnimator?.cancel()
                    if (!hasDismissed) {
                        hasDismissed = true
                        onDismissFinished()
                    }
                }
            }
            animator.start()
        }
        startConnectorRedrawPulse(ANIMATION_DURATION + maxOf(0, lastIndex) * STAGGER_DELAY + 32L)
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
            val minBtnY = itemOffsets.minOfOrNull { fabCenterY + it.second } ?: fabCenterY.toFloat()
            val maxBtnY = itemOffsets.maxOfOrNull { fabCenterY + it.second } ?: fabCenterY.toFloat()
            val midY = (minBtnY + maxBtnY) / 2f
            val exclusionTop = minOf(minBtnY - buttonSize, midY - 100f * density).roundToInt().coerceAtLeast(0)
            val exclusionBottom = maxOf(maxBtnY + buttonSize, midY + 100f * density).roundToInt().coerceAtMost(height)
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
        connectorAnimator?.cancel()
        connectorAnimator = null
        holdHandler.removeCallbacks(centerHoldRunnable)
        isCenterHoldPending = false
        isCenterHoldActive = false
        itemViews.forEach { it.animate().cancel() }
    }
}
