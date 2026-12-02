// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.services.handlers

import android.accessibilityservice.AccessibilityService
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.PathInterpolator
import androidx.core.content.getSystemService
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.ui.features.system.quickball.FanLayout
import com.labibrafat.sidekick.ui.features.system.quickball.FloatPanelView
import com.labibrafat.sidekick.ui.features.system.quickball.FloatTouchView
import com.labibrafat.sidekick.ui.features.system.quickball.GestureListener
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallHud
import com.labibrafat.sidekick.ui.features.system.quickball.SideKickView
import com.labibrafat.sidekick.utils.QuickBallHaptics
import kotlin.math.abs
import kotlin.math.roundToInt

class SidekickHandler(
    private val service: AccessibilityService,
) {
    companion object {
        private const val TAG = "SidekickHandler"
        private const val EDGE_PADDING_DP = 4f
        private const val MAX_VISIBILITY_RETRIES = 5
        private const val VISIBILITY_RETRY_DELAY_MS = 400L

        internal fun computeStashDelayMs(configuredDelayMs: Long): Long =
            configuredDelayMs.coerceIn(500L, 5000L)

        internal fun shouldStartInactivityTimer(
            stickToEdge: Boolean,
            isExpanded: Boolean,
            isDragging: Boolean,
            isTouchingFab: Boolean,
        ): Boolean = stickToEdge && !isExpanded && !isDragging && !isTouchingFab
    }

    private val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val windowHelper = OverlayWindowHelper(service, windowManager)
    private val keyguardManager by lazy { service.getSystemService<KeyguardManager>() }
    private val settings = SettingsRepository(service)
    private val handler = Handler(Looper.getMainLooper())
    private val actionDispatcher = QuickBallActionDispatcher(service, settings, keyguardManager, handler)

    private val density get() = service.resources.displayMetrics.density
    private val fabSizePx get() = (settings.getQuickBallSize() * density).roundToInt()
    private val edgePaddingPx get() = (EDGE_PADDING_DP * density).roundToInt()
    private val topBoundary get() = (80f * density).roundToInt()
    private val bottomBoundary get() = (80f * density).roundToInt()

    private var fabView: FloatTouchView? = null
    private var fabParams: WindowManager.LayoutParams? = null

    private var pillView: SideKickView? = null
    private var pillParams: WindowManager.LayoutParams? = null

    private var menuView: FloatPanelView? = null
    private var menuParams: WindowManager.LayoutParams? = null

    private var isOnRight = true
    private var fabX = 0
    private var fabY = 0
    private var preImeFabY: Int? = null
    private var lastImeTargetY: Int? = null

    private var isExpanded = false
    private var isDragging = false
    private var isTouchingFab = false
    private var isStashed = false
    private var isStashing = false
    private var fabAnimator: ValueAnimator? = null
    private var imeAnimator: ValueAnimator? = null
    private var lastForegroundPackage = ""
    private var visibilityRetryCount = 0

    private val stashRunnable = Runnable { stashFab(animated = true) }
    private val visibilityRetryRunnable = Runnable {
        if (settings.isQuickBallEnabled()) {
            refreshBallVisibility()
        }
    }

    fun init() {
        updateState()
    }

    fun updateState() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { updateState() }
            return
        }

        if (!settings.isQuickBallEnabled()) {
            destroy()
            return
        }

        visibilityRetryCount = 0
        actionDispatcher.ensureActive()

        val isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        isOnRight = if (isLandscape) {
            settings.getQuickBallLandscapePositionSide() == 0
        } else {
            settings.getQuickBallPositionSide() == 0
        }

        refreshBallVisibility()
        updateFabAppearance()
        updatePillAppearance()
        if (fabView != null && menuView == null && !isStashed && !isStashing && !isExpanded && !isDragging && !isTouchingFab) {
            resetInactivityTimer()
        }
    }

    fun onScreenOff() {
        handler.post {
            cancelPendingScreenshotRunnables()
            val wasDragging = isDragging || isTouchingFab
            isDragging = false
            isTouchingFab = false
            fabAnimator?.cancel()
            fabAnimator = null
            imeAnimator?.cancel()
            imeAnimator = null
            lastImeTargetY = null
            QuickBallHud.dismiss()
            fabView?.resetTouchState()
            pillView?.resetTouchState()
            removeMenuWindow()
            isExpanded = false
            fabView?.setExpanded(false, animate = false)
            if (settings.isQuickBallShowLockscreen()) {
                if (wasDragging) {
                    snapToEdge()
                }
                stashFab(animated = false)
            } else {
                hideAll()
            }
        }
    }

    fun onForegroundPackage(packageName: String) {
        if (lastForegroundPackage == packageName) return
        lastForegroundPackage = packageName
        refreshBallVisibility()
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        val isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        visibilityRetryCount = 0
        removeMenuWindow()
        isExpanded = false
        fabView?.setExpanded(false, animate = false)
        recalculatePosition(isLandscape)
        refreshBallVisibility(isLandscape)
        updateFabAppearance()
        updatePillAppearance()
    }

    fun onWindowsChanged() {
        refreshBallVisibility()
        adjustPositionForKeyboard()
    }

    fun destroy() {
        visibilityRetryCount = 0
        handler.removeCallbacks(visibilityRetryRunnable)
        actionDispatcher.destroy()
        QuickBallHud.dismiss()
        fabAnimator?.cancel()
        fabAnimator = null
        imeAnimator?.cancel()
        imeAnimator = null
        lastImeTargetY = null
        preImeFabY = null
        stopInactivityTimer()
        removeMenuWindow()
        removePillWindow()
        removeFabWindow()
        isExpanded = false
        isDragging = false
        isTouchingFab = false
        isStashing = false
        isStashed = false
        handler.removeCallbacksAndMessages(null)
    }

    // Visibility engine

    private fun refreshBallVisibility(
        isLandscapeOverride: Boolean =
            service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
    ) {
        if (!settings.isQuickBallEnabled()) {
            destroy()
            return
        }

        actionDispatcher.ensureActive()

        val isLocked = keyguardManager?.isKeyguardLocked == true
        if (isLocked) {
            if (settings.isQuickBallShowLockscreen()) {
                if (!isExpanded) {
                    showBall()
                    if (settings.isQuickBallStickToEdge() && !isStashed && !isStashing) {
                        stashFab(animated = false)
                    }
                }
            } else {
                hideAll()
            }
            return
        }

        if (isLandscapeOverride && settings.isQuickBallHideLandscape()) {
            hideAll()
            return
        }

        val autoHideApps = settings.getQuickBallAutoHideApps()
        if (lastForegroundPackage.isNotEmpty() && autoHideApps.contains(lastForegroundPackage)) {
            hideAll()
            return
        }

        showBall()
    }

    private fun showBall() {
        if (isExpanded && menuView?.parent != null) {
            return
        }
        // windowManager.addView assigns parent synchronously; only recreate if actually detached from parent.
        if (fabView != null && fabView?.parent == null) {
            removeFabWindow()
            isStashed = false
        }
        if (pillView != null && pillView?.parent == null) {
            removePillWindow()
        }

        if (isStashed) {
            if (!settings.isQuickBallStickToEdge()) {
                unstashFab(animated = false)
                return
            }
            if (pillView == null) {
                showPill()
            } else if (!isExpanded) {
                pillView?.alpha = 1.0f
            }
            return
        }

        if (fabView == null) {
            createFabWindow()
            if (fabView == null) return
            isStashed = false
            if (settings.isQuickBallStickToEdge()) {
                stashFab(animated = false)
            } else {
                resetInactivityTimer()
            }
        }
    }

    private fun hideAll() {
        visibilityRetryCount = 0
        cancelPendingScreenshotRunnables()
        handler.removeCallbacks(visibilityRetryRunnable)
        fabAnimator?.cancel()
        fabAnimator = null
        imeAnimator?.cancel()
        imeAnimator = null
        lastImeTargetY = null
        preImeFabY = null
        stopInactivityTimer()
        removeMenuWindow()
        removePillWindow()
        removeFabWindow()
        isExpanded = false
        isDragging = false
        isTouchingFab = false
        isStashing = false
        isStashed = false
    }

    // FAB window management

    @SuppressLint("ClickableViewAccessibility")
    private fun createFabWindow() {
        if (fabView != null) return

        val (screenWidth, screenHeight) = getScreenDimensions()
        val isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        isOnRight = if (isLandscape) {
            settings.getQuickBallLandscapePositionSide() == 0
        } else {
            settings.getQuickBallPositionSide() == 0
        }
        val savedYRatio = if (isLandscape) {
            settings.getQuickBallLandscapePositionY()
        } else {
            settings.getQuickBallPositionY()
        }
        fabY = clampFabY((screenHeight * savedYRatio).roundToInt(), screenHeight)
        fabX = clampFabX(getEdgeX(screenWidth), screenWidth)

        fabParams = createOverlayParams(fabSizePx, fabSizePx).apply {
            x = fabX
            y = fabY
        }

        var initialWindowX = 0
        var initialWindowY = 0
        var screenW = 0
        var screenH = 0

        fabView = FloatTouchView(service).apply {
            onRight = this@SidekickHandler.isOnRight
            setExpanded(isExpanded, animate = false)

            listener = object : GestureListener {
                override fun onTouchDown() {
                    isTouchingFab = true
                    stopInactivityTimer()
                    fabAnimator?.cancel()
                    val (sw, sh) = getScreenDimensions()
                    screenW = sw
                    screenH = sh
                    if (isStashing) {
                        isStashing = false
                        visibility = View.VISIBLE
                        alpha = 1.0f
                        fabX = getEdgeX(sw)
                        fabParams?.let { params ->
                            params.x = fabX
                            params.y = fabY
                            updateViewLayoutSafe(this@apply, params)
                        }
                    }
                    isStashed = false
                    initialWindowX = fabX
                    initialWindowY = fabY
                }

                override fun onTouchCancel() {
                    isTouchingFab = false
                    isDragging = false
                    resetInactivityTimer()
                }

                override fun onDragMove(dx: Float, dy: Float) {
                    if (isStashing) return
                    isDragging = true
                    stopInactivityTimer()
                    alpha = 1.0f

                    fabX = clampFabX((initialWindowX + dx).roundToInt(), screenW)
                    fabY = clampFabY((initialWindowY + dy).roundToInt(), screenH)

                    fabParams?.x = fabX
                    fabParams?.y = fabY
                    updateViewLayoutSafe(this@apply, fabParams)
                }

                override fun onDragEnd() {
                    isTouchingFab = false
                    isDragging = false
                    if (!isStashing) {
                        snapToEdge()
                    }
                }

                override fun onFlickStart() {
                    if (isExpanded) return
                    if (isStashed || isStashing) {
                        unstashFab(animated = false)
                    }
                    expandMenu(isFlick = true)
                }

                override fun onFlickMove(rawX: Float, rawY: Float) {
                    val localX = rawX - (menuParams?.x ?: 0)
                    val localY = rawY - (menuParams?.y ?: 0)
                    menuView?.updateHover(localX, localY)
                }

                override fun onFlickEnd() {
                    isTouchingFab = false
                    val handled = menuView?.handleRelease() == true
                    menuView?.isFlickMode = false
                    if (!handled) {
                        collapseMenu()
                    }
                }

                override fun onSingleTap() {
                    isTouchingFab = false
                    isDragging = false
                    if (isExpanded) {
                        collapseMenu()
                        return
                    }
                    if (isStashed || isStashing) {
                        unstashFab(animated = false)
                    }
                    expandMenu()
                }
            }
        }

        val added = addViewSafe(fabView ?: return, fabParams ?: return)
        if (!added) {
            fabView = null
            fabParams = null
            return
        }
        resetInactivityTimer()
    }

    private fun removeFabWindow() {
        fabView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            fabView = null
        }
        fabParams = null
    }

    private fun updateFabAppearance() {
        val fab = fabView ?: return
        val params = fabParams ?: return

        val (screenWidth, screenHeight) = getScreenDimensions()
        params.width = fabSizePx
        params.height = fabSizePx
        fab.onRight = isOnRight
        fab.updateAppearance()
        if (!isStashed && !isStashing) {
            fabX = clampFabX(getEdgeX(screenWidth), screenWidth)
            fabY = clampFabY(fabY, screenHeight)
            params.x = fabX
            params.y = fabY
            if (!settings.isQuickBallStickToEdge() && !isExpanded && !isDragging && !isTouchingFab) {
                fab.alpha = settings.getQuickBallIdleAlpha()
            }
            updateViewLayoutSafe(fab, params)
        }
    }

    private fun snapToEdge() {
        preImeFabY = null
        lastImeTargetY = null
        val (screenWidth, screenHeight) = getScreenDimensions()
        val isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        isOnRight = (fabX + fabSizePx / 2) > screenWidth / 2
        val targetYRatio = if (screenHeight > 0) fabY.toFloat() / screenHeight else 0.5f

        if (isLandscape) {
            settings.setQuickBallLandscapePositionSide(if (isOnRight) 0 else 1)
            settings.setQuickBallLandscapePositionY(targetYRatio)
        } else {
            settings.setQuickBallPositionSide(if (isOnRight) 0 else 1)
            settings.setQuickBallPositionY(targetYRatio)
        }
        fabView?.onRight = isOnRight

        val targetX = getEdgeX(screenWidth)
        val distance = abs(targetX - fabX)
        if (distance <= 2) {
            fabX = targetX
            fabParams?.x = targetX
            fabView?.let { updateViewLayoutSafe(it, fabParams) }
            resetInactivityTimer()
            return
        }
        val duration = (distance.toFloat() / screenWidth * 320f).coerceIn(160f, 300f).toLong()

        animateFabX(targetX, duration) {
            if (settings.isQuickBallHaptic()) {
                QuickBallHaptics.thresholdReached(service)
            }
            resetInactivityTimer()
        }
    }

    private fun stashFab(animated: Boolean = true) {
        if (isExpanded || (animated && (isDragging || isTouchingFab))) return
        stopInactivityTimer()
        val view = fabView ?: return
        val params = fabParams ?: return

        if (!settings.isQuickBallStickToEdge()) {
            val idleAlpha = settings.getQuickBallIdleAlpha()
            if (animated) {
                animateFabX(fabX, 220L, alpha = idleAlpha)
            } else {
                view.alpha = idleAlpha
            }
            return
        }

        if (isStashed) return
        val (screenWidth, _) = getScreenDimensions()
        val targetX = if (isOnRight) screenWidth + 100 else -fabSizePx - 100

        fabAnimator?.cancel()

        if (animated) {
            isStashing = true
            animateFabX(targetX, 240L, alpha = 0f) {
                isStashing = false
                isStashed = true
                view.visibility = View.GONE
                view.alpha = 0f
                params.x = targetX
                updateViewLayoutSafe(view, params)
                showPill()
            }
        } else {
            view.visibility = View.GONE
            view.alpha = 0f
            fabX = targetX
            params.x = targetX
            updateViewLayoutSafe(view, params)
            isStashed = true
            isStashing = false
            showPill()
        }
    }

    private fun unstashFab(animated: Boolean = true, onFinished: (() -> Unit)? = null) {
        if (!isStashed && !isStashing) {
            onFinished?.invoke()
            return
        }
        if (fabView == null) {
            createFabWindow()
            isStashed = false
        }
        val view = fabView ?: run {
            onFinished?.invoke()
            return
        }
        val params = fabParams ?: run {
            onFinished?.invoke()
            return
        }

        val (screenWidth, _) = getScreenDimensions()
        val targetX = getEdgeX(screenWidth)

        isStashing = false
        removePillWindow()
        fabAnimator?.cancel()
        view.visibility = View.VISIBLE
        view.alpha = 1.0f

        if (animated) {
            params.x = if (isOnRight) screenWidth - fabSizePx else 0
            updateViewLayoutSafe(view, params)
            fabX = params.x

            animateFabX(targetX, 220L, alpha = 1.0f) {
                isStashed = false
                if (!isExpanded) {
                    resetInactivityTimer()
                }
                onFinished?.invoke()
            }
        } else {
            view.alpha = 1.0f
            fabX = targetX
            params.x = targetX
            updateViewLayoutSafe(view, params)
            isStashed = false
            if (!isExpanded) {
                resetInactivityTimer()
            }
            onFinished?.invoke()
        }
    }

    private fun animateFabX(
        targetX: Int,
        duration: Long,
        alpha: Float? = null,
        onEnd: (() -> Unit)? = null,
    ) {
        val view = fabView ?: return
        val params = fabParams ?: return
        val startAlpha = view.alpha

        fabAnimator?.cancel()
        val animator = ValueAnimator.ofInt(fabX, targetX).apply {
            this.duration = duration
            interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            addUpdateListener { anim ->
                val currentX = anim.animatedValue as Int
                fabX = currentX
                params.x = currentX
                updateViewLayoutSafe(view, params)

                if (alpha != null) {
                    val fraction = anim.animatedFraction
                    view.alpha = startAlpha + (alpha - startAlpha) * fraction
                }
            }
            var isCancelled = false
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    isCancelled = true
                    isStashing = false
                }
                override fun onAnimationEnd(animation: Animator) {
                    if (!isCancelled) {
                        onEnd?.invoke()
                    }
                }
            })
        }
        fabAnimator = animator
        animator.start()
    }

    // Stashed pill window

    private fun computePillWindowWidthPx(): Int {
        val edgeOffsetPx = (settings.getQuickBallPillEdgeOffset() * density).roundToInt()
        val touchWidthPx = (settings.getQuickBallPillTouchWidth() * density).roundToInt()
        val thicknessPx = (settings.getQuickBallPillThickness() * density).coerceAtLeast(1f)
        // Reserve enough visual headroom for bulging styles/halos while allowing small touch widths at zero offset.
        val minVisibleSpanPx = edgeOffsetPx + (thicknessPx * 2.7f + 6f * density).roundToInt().coerceAtLeast((16f * density).roundToInt())
        return maxOf(touchWidthPx, minVisibleSpanPx)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showPill() {
        if (pillView != null && pillView?.parent == null) {
            removePillWindow()
        }
        if (pillView != null) return

        val pillWidth = computePillWindowWidthPx()
        val pillHeight = (settings.getQuickBallPillHeight() * density).roundToInt()
        val (screenWidth, _) = getScreenDimensions()

        val targetX = if (isOnRight) screenWidth - pillWidth else 0
        val targetY = fabY + (fabSizePx - pillHeight) / 2

        val view = SideKickView(service).apply {
            onRight = this@SidekickHandler.isOnRight
            listener = object : GestureListener {
                override fun onSingleTap() {
                    removePillWindow()
                    unstashFab(animated = false)
                    expandMenu()
                }

                override fun onFlickStart() {
                    if (isExpanded) return
                    pillView?.alpha = 0f
                    revealFabDuringFlick()
                    expandMenu(isFlick = true)
                    menuView?.isFlickMode = true
                }

                override fun onFlickMove(rawX: Float, rawY: Float) {
                    val localX = rawX - (menuParams?.x ?: 0)
                    val localY = rawY - (menuParams?.y ?: 0)
                    menuView?.updateHover(localX, localY)
                }

                override fun onFlickEnd() {
                    val handled = menuView?.handleRelease() == true
                    menuView?.isFlickMode = false
                    if (!handled) {
                        collapseMenu()
                        stashFab(animated = false)
                        pillView?.alpha = 1.0f
                    } else {
                        removePillWindow()
                        unstashFab(animated = false)
                    }
                }

                override fun onDoubleTap() = executeGestureAction("DOUBLE_TAP")
                override fun onTripleTap() = executeGestureAction("TRIPLE_TAP")
                override fun onLongPress() = executeGestureAction("LONG_PRESS")
                override fun onSwipeUp() = executeGestureAction("SWIPE_UP")
                override fun onSwipeDown() = executeGestureAction("SWIPE_DOWN")
            }
        }

        val params = createOverlayParams(pillWidth, pillHeight).apply {
            x = targetX
            y = targetY
        }

        if (addViewSafe(view, params)) {
            pillView = view
            pillParams = params
            adjustPositionForKeyboard(animated = false)
        } else {
            pillView = null
            pillParams = null
        }
    }

    private fun removePillWindow() {
        pillView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            pillView = null
        }
        pillParams = null
    }

    private fun updatePillAppearance() {
        val pill = pillView ?: return
        val params = pillParams ?: return

        val pillWidth = computePillWindowWidthPx()
        val pillHeight = (settings.getQuickBallPillHeight() * density).roundToInt()
        val (screenWidth, _) = getScreenDimensions()

        params.width = pillWidth
        params.height = pillHeight
        params.x = if (isOnRight) screenWidth - pillWidth else 0
        params.y = fabY + (fabSizePx - pillHeight) / 2
        if (!isExpanded) {
            pill.alpha = 1.0f
        }

        pill.onRight = isOnRight
        pill.update()
        updateViewLayoutSafe(pill, params)
    }

    private fun executeGestureAction(gestureName: String) {
        if (!settings.isQuickBallGesturesEnabled()) return
        val action = settings.getQuickBallGestureAction(gestureName) ?: return
        executeAction(action, wasExpanded = false)
        resetInactivityTimer()
    }

    // Expanded radial menu window

    private fun expandMenu(isFlick: Boolean = false) {
        if (isExpanded) return
        removeMenuWindow()
        isExpanded = true
        fabView?.setExpanded(true)
        stopInactivityTimer()
        if (settings.isQuickBallHaptic()) {
            QuickBallHaptics.openClick(service)
        }

        val (screenWidth, screenHeight) = getScreenDimensions()
        val actualFabX = getEdgeX(screenWidth)
        val buttonSizePx = (settings.getQuickBallMenuSize() * density).roundToInt()
        val radiusPx = (settings.getQuickBallMenuRadius() * density).roundToInt()
        val slotCount = settings.getQuickBallSlotCount()
        val actionList = (1..slotCount).map { settings.getQuickBallSlotAction(it) }

        // Size window from the computed FanLayout extents so outer-ring buttons + 1.24x hover stay inside bounds.
        val hoverMarginPx = (buttonSizePx * 1.24f / 2f).roundToInt() + (12f * density).roundToInt()
        val layoutPreview = FanLayout.compute(
            count = actionList.size,
            buttonSize = buttonSizePx.toFloat(),
            radius = radiusPx.toFloat(),
            halfFab = fabSizePx / 2f,
            density = density,
            maxHalfSpan = (screenHeight / 2f - hoverMarginPx).coerceAtLeast(buttonSizePx.toFloat()),
        )
        val maxReachX = (layoutPreview.offsets.maxOfOrNull { abs(it.first) } ?: radiusPx.toFloat()).roundToInt() + hoverMarginPx
        val maxReachY = maxOf(
            (layoutPreview.offsets.maxOfOrNull { abs(it.second) } ?: radiusPx.toFloat()).roundToInt() + hoverMarginPx,
            layoutPreview.arcRadius.roundToInt() + hoverMarginPx,
        )

        val menuWidth = (maxReachX + fabSizePx).coerceIn(fabSizePx * 2, screenWidth)
        val menuHeight = (2 * maxReachY + fabSizePx).coerceIn(fabSizePx * 2, screenHeight)

        val windowX = if (isOnRight) screenWidth - menuWidth else 0
        val windowY = (fabY + fabSizePx / 2 - menuHeight / 2).coerceIn(0, (screenHeight - menuHeight).coerceAtLeast(0))

        val localFabX = actualFabX - windowX
        val localFabY = fabY - windowY

        var dragOriginX = 0
        var dragOriginY = 0
        var dragScreenW = screenWidth
        var dragScreenH = screenHeight

        lateinit var panel: FloatPanelView
        panel = FloatPanelView(
            context = service,
            fabX = localFabX,
            fabY = localFabY,
            fabSize = fabSizePx,
            actions = actionList,
            isOnRight = isOnRight,
            panelHeight = menuHeight,
            onDismiss = {
                collapseMenu()
            },
            onDismissFinished = {
                if (menuView === panel) {
                    removeMenuWindow()
                }
                if (keyguardManager?.isKeyguardLocked == true) {
                    stashFab(animated = false)
                } else if (pillView == null) {
                    resetInactivityTimer()
                }
                adjustPositionForKeyboard(animated = true)
            },
            onActionClicked = { action ->
                collapseMenu()
                executeAction(action, wasExpanded = true)
            },
            onCenterHoldMoveStart = {
                stopInactivityTimer()
                fabAnimator?.cancel()
                isExpanded = false
                isDragging = true
                isStashed = false
                isStashing = false
                preImeFabY = null
                lastImeTargetY = null
                dragOriginX = fabX
                dragOriginY = fabY
                val (sw, sh) = getScreenDimensions()
                dragScreenW = sw
                dragScreenH = sh
                fabView?.setExpanded(false, animate = true)
                fabView?.animate()?.scaleX(0.92f)?.scaleY(0.92f)?.alpha(0.9f)?.setDuration(150L)?.start()
            },
            onCenterDragMove = { dx, dy ->
                fabX = clampFabX((dragOriginX + dx).roundToInt(), dragScreenW)
                fabY = clampFabY((dragOriginY + dy).roundToInt(), dragScreenH)
                fabParams?.let { params ->
                    params.x = fabX
                    params.y = fabY
                    fabView?.let { updateViewLayoutSafe(it, params) }
                }
            },
            onCenterDragEnd = {
                isDragging = false
                fabView?.animate()?.scaleX(1f)?.scaleY(1f)?.alpha(1.0f)?.setDuration(160L)?.start()
                if (menuView === panel) {
                    removeMenuWindow()
                }
                if (!isStashing) {
                    snapToEdge()
                }
                adjustPositionForKeyboard(animated = true)
            },
        )
        menuView = panel

        menuParams = createOverlayParams(
            menuWidth,
            menuHeight,
        ).apply {
            this.x = windowX
            this.y = windowY
            flags = flags or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }

        if (!addViewSafe(menuView ?: return, menuParams ?: return)) {
            menuView = null
            menuParams = null
            isExpanded = false
            fabView?.setExpanded(false)
            pillView?.alpha = 1.0f
            return
        }
        menuView?.animateExpand(isFast = isFlick)
    }

    private fun collapseMenu() {
        pillView?.alpha = 1.0f
        if (!isExpanded) return
        isExpanded = false
        fabView?.setExpanded(false)

        menuParams?.let { params ->
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            updateViewLayoutSafe(menuView ?: return@let, params)
        }

        menuView?.animateCollapse()
    }

    private fun executeAction(action: Action, wasExpanded: Boolean) {
        actionDispatcher.execute(action, wasExpanded)
    }

    private fun cancelPendingScreenshotRunnables() {
        actionDispatcher.cancelPending()
    }

    private fun removeMenuWindow() {
        menuView?.let {
            it.animate().setListener(null)
            it.animate().cancel()
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            menuView = null
        }
        menuParams = null
    }

    // Helpers & calculations

    private fun revealFabDuringFlick() {
        stopInactivityTimer()
        fabAnimator?.cancel()
        isStashing = false
        if (fabView == null || fabView?.parent == null) {
            removeFabWindow()
            createFabWindow()
        }
        val view = fabView ?: return
        val params = fabParams ?: return
        val (screenWidth, _) = getScreenDimensions()
        val targetX = getEdgeX(screenWidth)
        fabX = targetX
        params.x = targetX
        params.y = fabY
        view.visibility = View.VISIBLE
        view.alpha = 1.0f
        isStashed = false
        updateViewLayoutSafe(view, params)
    }

    private fun resetInactivityTimer() {
        stopInactivityTimer()
        if (shouldStartInactivityTimer(settings.isQuickBallStickToEdge(), isExpanded, isDragging, isTouchingFab)) {
            val delay = computeStashDelayMs(settings.getQuickBallStashDelay())
            handler.postDelayed(stashRunnable, delay)
        }
    }

    private fun stopInactivityTimer() {
        handler.removeCallbacks(stashRunnable)
    }

    private fun recalculatePosition(
        isLandscape: Boolean = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
    ) {
        preImeFabY = null
        lastImeTargetY = null
        imeAnimator?.cancel()
        imeAnimator = null
        val (screenWidth, screenHeight) = getScreenDimensions()
        isOnRight = if (isLandscape) {
            settings.getQuickBallLandscapePositionSide() == 0
        } else {
            settings.getQuickBallPositionSide() == 0
        }
        val savedYRatio = if (isLandscape) {
            settings.getQuickBallLandscapePositionY()
        } else {
            settings.getQuickBallPositionY()
        }
        fabY = clampFabY((screenHeight * savedYRatio).roundToInt(), screenHeight)
        fabView?.onRight = isOnRight

        if (isStashed || isStashing) {
            updatePillAppearance()
            adjustPositionForKeyboard(animated = false)
            return
        }

        fabX = clampFabX(getEdgeX(screenWidth), screenWidth)

        fabParams?.let { params ->
            params.x = fabX
            params.y = fabY
            fabView?.let { updateViewLayoutSafe(it, params) }
        }
        adjustPositionForKeyboard(animated = false)
    }

    private fun adjustPositionForKeyboard(animated: Boolean = true) {
        if (!settings.isQuickBallEnabled() || isDragging || isExpanded) return
        if (fabView == null && pillView == null) return

        val (screenWidth, screenHeight) = getScreenDimensions()
        if (screenHeight <= 0) return

        val keyboardTopPx = windowHelper.computeKeyboardTopPx(screenWidth, screenHeight, isOnRight, density)
        val pillHeight = (settings.getQuickBallPillHeight() * density).roundToInt()
        val maxBottomFromFabY = maxOf(fabSizePx, (fabSizePx + pillHeight) / 2)
        val clearancePx = (16f * density).roundToInt()
        val maxAllowedTopY = (screenHeight - fabSizePx - bottomBoundary).coerceAtLeast(0)
        val minNormalY = topBoundary.coerceAtMost(maxAllowedTopY)

        if (keyboardTopPx != null) {
            val rawMaxAboveKeyboard = (keyboardTopPx - maxBottomFromFabY - clearancePx).coerceAtLeast(0)
            val safeMinY = minOf(minNormalY, rawMaxAboveKeyboard)
            val maxAllowedFabY = rawMaxAboveKeyboard.coerceAtLeast(safeMinY)
            val baselineY = preImeFabY ?: fabY
            if (baselineY > maxAllowedFabY) {
                if (preImeFabY == null) {
                    preImeFabY = fabY
                }
                animateOverlayY(maxAllowedFabY, animated)
            } else if (preImeFabY != null) {
                val restoreY = baselineY.coerceIn(minNormalY, maxAllowedTopY)
                preImeFabY = null
                animateOverlayY(restoreY, animated)
            }
        } else if (preImeFabY != null) {
            val restoreY = preImeFabY!!.coerceIn(minNormalY, maxAllowedTopY)
            preImeFabY = null
            animateOverlayY(restoreY, animated)
        }
    }

    private fun animateOverlayY(targetY: Int, animated: Boolean) {
        if (imeAnimator?.isRunning == true && lastImeTargetY == targetY) {
            return
        }
        lastImeTargetY = targetY
        imeAnimator?.cancel()
        imeAnimator = null
        if (!animated || abs(targetY - fabY) <= 2) {
            applyOverlayY(targetY)
            return
        }
        val animator = ValueAnimator.ofInt(fabY, targetY).apply {
            duration = 200L
            interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
            addUpdateListener { anim ->
                applyOverlayY(anim.animatedValue as Int)
            }
        }
        imeAnimator = animator
        animator.start()
    }

    private fun applyOverlayY(newY: Int) {
        fabY = newY
        fabParams?.let { params ->
            params.y = newY
            fabView?.let { if (!isStashed && !isStashing) updateViewLayoutSafe(it, params) }
        }
        pillParams?.let { params ->
            val pillHeight = (settings.getQuickBallPillHeight() * density).roundToInt()
            params.y = newY + (fabSizePx - pillHeight) / 2
            pillView?.let { updateViewLayoutSafe(it, params) }
        }
    }

    private fun clampFabX(x: Int, screenWidth: Int): Int =
        windowHelper.clampX(x, screenWidth, fabSizePx)

    private fun clampFabY(y: Int, screenHeight: Int): Int =
        windowHelper.clampY(y, screenHeight, fabSizePx, topBoundary, bottomBoundary)

    private fun getEdgeX(screenWidth: Int = getScreenDimensions().first): Int {
        return clampFabX(
            if (isOnRight) screenWidth - fabSizePx - edgePaddingPx else edgePaddingPx,
            screenWidth,
        )
    }

    private fun getScreenDimensions(): Pair<Int, Int> = windowHelper.getScreenDimensions()

    private fun createOverlayParams(width: Int, height: Int): WindowManager.LayoutParams =
        windowHelper.createOverlayParams(width, height)

    private fun addViewSafe(view: View, params: WindowManager.LayoutParams): Boolean =
        windowHelper.addViewSafe(
            view = view,
            params = params,
            onBadToken = { scheduleVisibilityRetry() },
            onSuccess = {
                visibilityRetryCount = 0
                handler.removeCallbacks(visibilityRetryRunnable)
            },
        )

    private fun scheduleVisibilityRetry() {
        if (visibilityRetryCount >= MAX_VISIBILITY_RETRIES) {
            Log.w(TAG, "Exhausted overlay visibility retries ($MAX_VISIBILITY_RETRIES)")
            return
        }
        visibilityRetryCount++
        handler.removeCallbacks(visibilityRetryRunnable)
        handler.postDelayed(visibilityRetryRunnable, VISIBILITY_RETRY_DELAY_MS)
    }

    private fun updateViewLayoutSafe(view: View, params: ViewGroup.LayoutParams?) =
        windowHelper.updateViewLayoutSafe(view, params)
}
