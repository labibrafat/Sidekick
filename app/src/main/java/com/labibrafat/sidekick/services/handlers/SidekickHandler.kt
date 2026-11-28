/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Handlers
 * File: SidekickHandler.kt
 * Description: Background handler managing the Sidekick floating overlay, gestures, and radial shortcuts.
 */

package com.labibrafat.sidekick.services.handlers

import android.accessibilityservice.AccessibilityService
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityWindowInfo
import android.view.animation.PathInterpolator
import androidx.core.content.getSystemService
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.utils.IslandHaptics
import com.labibrafat.sidekick.services.automation.executors.CombinedActionExecutor
import com.labibrafat.sidekick.services.SidekickService
import com.labibrafat.sidekick.ui.activities.LockscreenActionActivity
import com.labibrafat.sidekick.ui.features.system.quickball.FloatPanelView
import com.labibrafat.sidekick.ui.features.system.quickball.FloatTouchView
import com.labibrafat.sidekick.ui.features.system.quickball.GestureListener
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallHud
import com.labibrafat.sidekick.ui.features.system.quickball.SideKickView
import com.labibrafat.sidekick.utils.HapticUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class SidekickHandler(
    private val service: AccessibilityService,
) {
    companion object {
        private const val TAG = "SidekickHandler"
        private const val EDGE_PADDING_DP = 4f

        internal fun computeStashDelayMs(configuredDelayMs: Long): Long =
            configuredDelayMs.coerceIn(500L, 8000L)

        internal fun shouldStartInactivityTimer(
            stickToEdge: Boolean,
            isExpanded: Boolean,
            isDragging: Boolean,
            isTouchingFab: Boolean,
        ): Boolean = stickToEdge && !isExpanded && !isDragging && !isTouchingFab
    }

    private val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val keyguardManager by lazy { service.getSystemService<KeyguardManager>() }
    private val settings = SettingsRepository(service)
    private val handler = Handler(Looper.getMainLooper())
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val density get() = service.resources.displayMetrics.density
    private val fabSizePx get() = (settings.getQuickBallSize() * density).roundToInt()
    private val edgePaddingPx get() = (EDGE_PADDING_DP * density).roundToInt()
    private val topBoundary get() = (80f * density).roundToInt()
    private val bottomBoundary get() = (80f * density).roundToInt()

    // Views & LayoutParams
    private var fabView: FloatTouchView? = null
    private var fabParams: WindowManager.LayoutParams? = null

    private var pillView: SideKickView? = null
    private var pillParams: WindowManager.LayoutParams? = null

    private var menuView: FloatPanelView? = null
    private var menuParams: WindowManager.LayoutParams? = null

    // Position State
    private var isOnRight = true
    private var fabX = 0
    private var fabY = 0
    private var preImeFabY: Int? = null

    // Lifecycle & Movement State
    private var isExpanded = false
    private var isDragging = false
    private var isTouchingFab = false
    private var isStashed = false
    private var isStashing = false
    private var fabAnimator: ValueAnimator? = null
    private var imeAnimator: ValueAnimator? = null
    private var lastForegroundPackage = ""

    private val stashRunnable = Runnable { stashFab(animated = true) }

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

        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        }

        val isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        isOnRight = if (isLandscape) {
            settings.getQuickBallLandscapePositionSide() == 0
        } else {
            settings.getQuickBallPositionSide() == 0
        }

        refreshBallVisibility()
        updateFabAppearance()
        updatePillAppearance()
        if (fabView != null && !isStashed && !isStashing && !isExpanded && !isDragging && !isTouchingFab) {
            resetInactivityTimer()
        }
    }

    fun onScreenOff() {
        handler.post {
            collapseMenu()
            if (settings.isQuickBallShowLockscreen()) {
                stashFab(animated = false)
            } else {
                hideAll()
            }
        }
    }

    fun onForegroundPackage(packageName: String) {
        lastForegroundPackage = packageName
        refreshBallVisibility()
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        refreshBallVisibility()
        recalculatePosition()
    }

    fun onWindowsChanged() {
        refreshBallVisibility()
        adjustPositionForKeyboard()
    }

    fun destroy() {
        scope.cancel()
        QuickBallHud.dismiss()
        fabAnimator?.cancel()
        fabAnimator = null
        imeAnimator?.cancel()
        imeAnimator = null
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

    /* -------------------- Visibility Engine -------------------- */

    private fun refreshBallVisibility() {
        if (!settings.isQuickBallEnabled()) {
            destroy()
            return
        }

        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        }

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

        val isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (isLandscape && settings.isQuickBallHideLandscape()) {
            hideAll()
            return
        }

        val autoHideApps = settings.getQuickBallAutoHideApps()
        if (autoHideApps.contains(lastForegroundPackage)) {
            hideAll()
            return
        }

        showBall()
    }

    private fun showBall() {
        if (fabView?.isAttachedToWindow == false) {
            removeFabWindow()
            isStashed = false
        }
        if (pillView?.isAttachedToWindow == false) {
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
        fabAnimator?.cancel()
        fabAnimator = null
        imeAnimator?.cancel()
        imeAnimator = null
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

    /* -------------------- FAB Window Management -------------------- */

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
        fabY = (screenHeight * savedYRatio).roundToInt().coerceIn(topBoundary, screenHeight - fabSizePx - bottomBoundary)
        fabX = getEdgeX(screenWidth)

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

                    fabX = (initialWindowX + dx).roundToInt().coerceIn(0, screenW - fabSizePx)
                    fabY = (initialWindowY + dy).roundToInt().coerceIn(topBoundary, screenH - fabSizePx - bottomBoundary)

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
                        unstashFab()
                    }
                    if (settings.isQuickBallHaptic()) {
                        IslandHaptics.openClick(service)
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

        params.width = fabSizePx
        params.height = fabSizePx
        fab.updateAppearance()
        if (!isStashed && !isStashing) {
            updateViewLayoutSafe(fab, params)
        }
    }

    private fun snapToEdge() {
        preImeFabY = null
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
                IslandHaptics.thresholdReached(service)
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
        val idleAlpha = settings.getQuickBallIdleAlpha()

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
                resetInactivityTimer()
                onFinished?.invoke()
            }
        } else {
            view.alpha = 1.0f
            fabX = targetX
            params.x = targetX
            updateViewLayoutSafe(view, params)
            isStashed = false
            resetInactivityTimer()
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

    /* -------------------- Stashed Pill Window -------------------- */

    private fun computePillWindowWidthPx(): Int {
        val edgeOffsetPx = (settings.getQuickBallPillEdgeOffset() * density).roundToInt()
        val touchWidthPx = (settings.getQuickBallPillTouchWidth() * density).roundToInt()
        val minVisibleSpanPx = edgeOffsetPx + (22f * density).roundToInt()
        return maxOf(touchWidthPx, minVisibleSpanPx)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showPill() {
        if (pillView?.isAttachedToWindow == false) {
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
                    if (settings.isQuickBallHaptic()) {
                        IslandHaptics.openClick(service)
                    }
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

        pill.update()
        updateViewLayoutSafe(pill, params)
    }

    private fun executeGestureAction(gestureName: String) {
        if (!settings.isQuickBallGesturesEnabled()) return
        val action = settings.getQuickBallGestureAction(gestureName) ?: return
        executeAction(action)
        resetInactivityTimer()
    }

    /* -------------------- Expanded Radial Menu Window -------------------- */

    private fun expandMenu(isFlick: Boolean = false) {
        if (isExpanded) return
        isExpanded = true
        fabView?.setExpanded(true)
        stopInactivityTimer()
        if (settings.isQuickBallHaptic()) {
            IslandHaptics.openClick(service)
        }

        val (screenWidth, screenHeight) = getScreenDimensions()
        val actualFabX = getEdgeX(screenWidth)
        val density = service.resources.displayMetrics.density

        val radiusPx = (settings.getQuickBallMenuRadius() * density).toInt()
        val buttonSizePx = (settings.getQuickBallMenuSize() * density).toInt()
        val maxReach = radiusPx + buttonSizePx + (36 * density).toInt()

        val menuWidth = (maxReach + fabSizePx).coerceAtMost(screenWidth)
        val menuHeight = (2 * maxReach + fabSizePx).coerceAtMost(screenHeight)

        val windowX = if (isOnRight) screenWidth - menuWidth else 0
        val windowY = (fabY + fabSizePx / 2 - menuHeight / 2).coerceIn(0, (screenHeight - menuHeight).coerceAtLeast(0))

        val localFabX = actualFabX - windowX
        val localFabY = fabY - windowY

        val slotCount = settings.getQuickBallSlotCount()
        val actionList = (1..slotCount).map { settings.getQuickBallSlotAction(it) }

        var dragOriginX = 0
        var dragOriginY = 0
        var dragScreenW = screenWidth
        var dragScreenH = screenHeight

        menuView = FloatPanelView(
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
                removeMenuWindow()
                if (keyguardManager?.isKeyguardLocked == true) {
                    stashFab(animated = false)
                } else if (pillView == null) {
                    resetInactivityTimer()
                }
            },
            onActionClicked = { action ->
                collapseMenu()
                executeAction(action)
            },
            onCenterHoldMoveStart = {
                stopInactivityTimer()
                fabAnimator?.cancel()
                isExpanded = false
                isDragging = true
                isStashed = false
                isStashing = false
                preImeFabY = null
                dragOriginX = fabX
                dragOriginY = fabY
                val (sw, sh) = getScreenDimensions()
                dragScreenW = sw
                dragScreenH = sh
                fabView?.setExpanded(false, animate = true)
                fabView?.animate()?.scaleX(0.92f)?.scaleY(0.92f)?.alpha(0.9f)?.setDuration(150L)?.start()
            },
            onCenterDragMove = { dx, dy ->
                fabX = (dragOriginX + dx).roundToInt().coerceIn(0, dragScreenW - fabSizePx)
                fabY = (dragOriginY + dy).roundToInt().coerceIn(topBoundary, dragScreenH - fabSizePx - bottomBoundary)
                fabParams?.let { params ->
                    params.x = fabX
                    params.y = fabY
                    fabView?.let { updateViewLayoutSafe(it, params) }
                }
            },
            onCenterDragEnd = {
                isDragging = false
                fabView?.animate()?.scaleX(1f)?.scaleY(1f)?.alpha(1.0f)?.setDuration(160L)?.start()
                removeMenuWindow()
                if (!isStashing) {
                    snapToEdge()
                }
            },
        )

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

    private fun executeAction(action: Action) {
        if (settings.isQuickBallHaptic()) {
            IslandHaptics.commit(service)
        }
        if (opensUi(action)) {
            QuickBallHud.show(service, action)
            LockscreenActionActivity.start(service, action)
            return
        }

        when (action) {
            is Action.ToggleFlashlight -> {
                val fh = (service as? SidekickService)?.flashlightHandler
                val nextState = if (fh != null) {
                    fh.toggleFlashlight()
                } else {
                    scope.launch { CombinedActionExecutor.execute(service, action) }
                    null
                }
                val msg = when {
                    fh != null && nextState == true -> "Torch: ON"
                    fh != null && nextState == false -> "Torch: OFF"
                    fh != null -> "Torch Unavailable"
                    else -> "Torch Toggled"
                }
                QuickBallHud.show(service, action, customMessage = msg)
            }
            is Action.TurnOnFlashlight -> {
                val fh = (service as? SidekickService)?.flashlightHandler
                val succeeded = if (fh != null) {
                    fh.setTorch(true)
                } else {
                    scope.launch { CombinedActionExecutor.execute(service, action) }
                    true
                }
                QuickBallHud.show(
                    service,
                    action,
                    customMessage = if (succeeded) "Torch: ON" else "Torch Unavailable",
                )
            }
            is Action.TurnOffFlashlight -> {
                val fh = (service as? SidekickService)?.flashlightHandler
                val succeeded = if (fh != null) {
                    fh.setTorch(false)
                } else {
                    scope.launch { CombinedActionExecutor.execute(service, action) }
                    true
                }
                QuickBallHud.show(
                    service,
                    action,
                    customMessage = if (succeeded) "Torch: OFF" else "Torch Unavailable",
                )
            }
            is Action.Back -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
            is Action.Home -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
            is Action.RecentApps -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            }
            is Action.OpenNotifications -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            }
            is Action.OpenQuickSettings -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            }
            is Action.PowerDialog -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            }
            is Action.LockScreen -> {
                QuickBallHud.show(service, action)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            }
            is Action.TakeScreenshot -> {
                QuickBallHud.show(service, action)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            is Action.SplitScreen -> {
                QuickBallHud.show(service, action)
                @Suppress("DEPRECATION")
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            }
            else -> {
                QuickBallHud.show(service, action)
                scope.launch {
                    CombinedActionExecutor.execute(service, action)
                }
            }
        }
    }

    private fun opensUi(action: Action): Boolean =
        action is Action.OpenApp ||
            action is Action.AIAssistant ||
            action is Action.OpenCamera ||
            action is Action.OpenVideoCamera

    private fun removeMenuWindow() {
        menuView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            menuView = null
        }
        menuParams = null
    }

    /* -------------------- Helpers & Calculations -------------------- */

    private fun revealFabDuringFlick() {
        stopInactivityTimer()
        fabAnimator?.cancel()
        isStashing = false
        if (fabView == null || fabView?.isAttachedToWindow == false) {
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

    private fun recalculatePosition() {
        preImeFabY = null
        imeAnimator?.cancel()
        imeAnimator = null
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
        fabY = (screenHeight * savedYRatio).roundToInt().coerceIn(topBoundary, screenHeight - fabSizePx - bottomBoundary)
        fabView?.onRight = isOnRight

        if (isStashed || isStashing) {
            updatePillAppearance()
            adjustPositionForKeyboard(animated = false)
            return
        }

        fabX = getEdgeX(screenWidth)

        fabParams?.let { params ->
            params.x = fabX
            params.y = fabY
            fabView?.let { updateViewLayoutSafe(it, params) }
        }
        adjustPositionForKeyboard(animated = false)
    }

    /**
     * Returns the top screen Y coordinate of an active soft keyboard window, or null when hidden.
     */
    private fun computeKeyboardTopPx(screenHeight: Int): Int? {
        val minKeyboardHeight = (60f * density).roundToInt()
        val windowsList = runCatching { service.windows }.getOrNull() ?: return null
        val rect = Rect()
        var bestTop: Int? = null
        for (window in windowsList) {
            if (window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                window.getBoundsInScreen(rect)
                if (rect.height() >= minKeyboardHeight && rect.top > 0 && rect.top < screenHeight) {
                    bestTop = if (bestTop == null) rect.top else minOf(bestTop, rect.top)
                }
            }
        }
        return bestTop
    }

    /**
     * Smoothly lifts the Quick Ball / edge pill above any open keyboard and restores the saved Y
     * position once the keyboard closes.
     */
    private fun adjustPositionForKeyboard(animated: Boolean = true) {
        if (!settings.isQuickBallEnabled() || isDragging || isExpanded) return
        if (fabView == null && pillView == null) return

        val (_, screenHeight) = getScreenDimensions()
        if (screenHeight <= 0) return

        val keyboardTopPx = computeKeyboardTopPx(screenHeight)
        val pillHeight = (settings.getQuickBallPillHeight() * density).roundToInt()
        val maxBottomFromFabY = maxOf(fabSizePx, (fabSizePx + pillHeight) / 2)
        val clearancePx = (16f * density).roundToInt()
        val maxNormalY = (screenHeight - fabSizePx - bottomBoundary).coerceAtLeast(topBoundary)

        if (keyboardTopPx != null) {
            val maxAllowedFabY = (keyboardTopPx - maxBottomFromFabY - clearancePx)
                .coerceAtLeast(topBoundary)
            val baselineY = preImeFabY ?: fabY
            if (baselineY > maxAllowedFabY) {
                if (preImeFabY == null) {
                    preImeFabY = fabY
                }
                animateOverlayY(maxAllowedFabY, animated)
            } else if (preImeFabY != null) {
                val restoreY = baselineY.coerceIn(topBoundary, maxNormalY)
                preImeFabY = null
                animateOverlayY(restoreY, animated)
            }
        } else if (preImeFabY != null) {
            val restoreY = preImeFabY!!.coerceIn(topBoundary, maxNormalY)
            preImeFabY = null
            animateOverlayY(restoreY, animated)
        }
    }

    private fun animateOverlayY(targetY: Int, animated: Boolean) {
        if (abs(targetY - fabY) <= 2) {
            applyOverlayY(targetY)
            return
        }
        imeAnimator?.cancel()
        if (!animated) {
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

    private fun getEdgeX(screenWidth: Int = getScreenDimensions().first): Int {
        return if (isOnRight) screenWidth - fabSizePx - edgePaddingPx else edgePaddingPx
    }

    private fun getScreenDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = service.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun createOverlayParams(width: Int, height: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams().apply {
            this.width = width
            this.height = height
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            format = PixelFormat.TRANSLUCENT
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun addViewSafe(view: View, params: WindowManager.LayoutParams): Boolean {
        return try {
            windowManager.addView(view, params)
            true
        } catch (e: WindowManager.BadTokenException) {
            Log.w(TAG, "BadTokenException for overlay type ${params.type}, attempting fallback", e)
            if (params.type == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY &&
                android.provider.Settings.canDrawOverlays(service)
            ) {
                params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                try {
                    windowManager.addView(view, params)
                    true
                } catch (e2: Exception) {
                    Log.e(TAG, "Fallback to TYPE_APPLICATION_OVERLAY failed", e2)
                    scheduleVisibilityRetry()
                    false
                }
            } else {
                scheduleVisibilityRetry()
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add window", e)
            false
        }
    }

    private fun scheduleVisibilityRetry() {
        handler.postDelayed({
            if (settings.isQuickBallEnabled()) {
                refreshBallVisibility()
            }
        }, 400L)
    }

    private fun updateViewLayoutSafe(view: View, params: ViewGroup.LayoutParams?) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {}
    }
}
