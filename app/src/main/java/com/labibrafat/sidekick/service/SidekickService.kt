package com.labibrafat.sidekick.service

import android.accessibilityservice.AccessibilityService
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.animation.PathInterpolator
import com.labibrafat.sidekick.core.FloatPanelView
import com.labibrafat.sidekick.core.FloatTouchView
import com.labibrafat.sidekick.core.GestureListener
import com.labibrafat.sidekick.core.SideKickView
import com.labibrafat.sidekick.core.SidekickHaptics
import com.labibrafat.sidekick.data.SidekickAction
import com.labibrafat.sidekick.data.SidekickPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class SidekickService : AccessibilityService() {

    private val settings by lazy { SidekickPreferences(this) }
    private val actionDispatcher by lazy { ActionDispatcher(this) }
    private val windowManager by lazy { getSystemService(Context.WINDOW_SERVICE) as WindowManager }
    private val handler = Handler(Looper.getMainLooper())
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val density get() = resources.displayMetrics.density
    private val fabSizePx get() = (settings.getBallSize() * density).roundToInt()
    private val edgePaddingPx get() = (10f * density).roundToInt()

    // Windows
    private var fabView: FloatTouchView? = null
    private var fabParams: WindowManager.LayoutParams? = null

    private var pillView: SideKickView? = null
    private var pillParams: WindowManager.LayoutParams? = null

    private var menuView: FloatPanelView? = null
    private var menuParams: WindowManager.LayoutParams? = null

    // State
    private var isOnRight = true
    private var fabX = 0
    private var fabY = 0
    private var isExpanded = false
    private var isStashed = false
    private var isStashing = false
    private var fabAnimator: ValueAnimator? = null

    private val stashRunnable = Runnable { stashFab(animated = true) }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                collapseMenu()
                stashFab(animated = false)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        registerReceiver(screenReceiver, filter)

        scope.launch {
            settings.enabledFlow.collectLatest { enabled ->
                if (enabled) {
                    showOverlay()
                } else {
                    hideOverlay()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Can inspect foreground package changes here if app exclusion is enabled
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        recalculatePosition()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {}
        hideOverlay()
        scope.cancel()
        handler.removeCallbacksAndMessages(null)
    }

    private fun showOverlay() {
        if (!settings.isEnabled()) return
        val (screenWidth, screenHeight) = getScreenDimensions()
        isOnRight = settings.getPositionSide() == 0

        fabX = getEdgeX(screenWidth)
        fabY = (screenHeight * settings.getPositionYRatio()).roundToInt().coerceIn(100, screenHeight - 200)

        createFabWindow()
        resetInactivityTimer()
    }

    private fun hideOverlay() {
        stopInactivityTimer()
        removeMenuWindow()
        removePillWindow()
        removeFabWindow()
    }

    /* -------------------- Ball Window -------------------- */

    @SuppressLint("ClickableViewAccessibility")
    private fun createFabWindow() {
        if (fabView != null) return

        fabView = FloatTouchView(this).apply {
            onRight = this@SidekickService.isOnRight
            listener = object : GestureListener {
                override fun onTouchDown() {
                    stopInactivityTimer()
                }

                override fun onDragMove(dx: Float, dy: Float) {
                    val (screenWidth, screenHeight) = getScreenDimensions()
                    fabX = (fabX + dx.roundToInt()).coerceIn(0, screenWidth - fabSizePx)
                    fabY = (fabY + dy.roundToInt()).coerceIn(0, screenHeight - fabSizePx)
                    fabParams?.let { params ->
                        params.x = fabX
                        params.y = fabY
                        updateViewLayoutSafe(fabView ?: return, params)
                    }
                }

                override fun onDragEnd() {
                    snapToEdge()
                }

                override fun onFlickStart() {
                    if (isExpanded) return
                    if (isStashed || isStashing) {
                        unstashFab(animated = false)
                    }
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
                    }
                }

                override fun onSingleTap() {
                    if (isExpanded) {
                        collapseMenu()
                        return
                    }
                    if (isStashed || isStashing) {
                        unstashFab()
                    }
                    if (settings.isHaptic()) {
                        SidekickHaptics.openClick(this@SidekickService)
                    }
                    expandMenu()
                }
            }
        }

        fabParams = createOverlayParams(fabSizePx, fabSizePx).apply {
            x = fabX
            y = fabY
        }

        addViewSafe(fabView ?: return, fabParams ?: return)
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

    private fun snapToEdge() {
        val (screenWidth, screenHeight) = getScreenDimensions()
        val centerX = fabX + fabSizePx / 2
        isOnRight = centerX >= screenWidth / 2
        settings.setPositionSide(if (isOnRight) 0 else 1)
        settings.setPositionYRatio(fabY.toFloat() / screenHeight.coerceAtLeast(1))

        fabView?.onRight = isOnRight
        val targetX = getEdgeX(screenWidth)
        val distance = abs(targetX - fabX)
        val duration = (distance.toFloat() / screenWidth * 320f).coerceIn(160f, 300f).toLong()

        animateFabX(targetX, duration) {
            if (settings.isHaptic()) {
                SidekickHaptics.thresholdReached(this)
            }
            resetInactivityTimer()
        }
    }

    private fun stashFab(animated: Boolean = true) {
        if (isExpanded) return
        val view = fabView ?: return
        val params = fabParams ?: return

        if (!settings.isStickToEdge()) {
            val idleAlpha = settings.getIdleAlpha()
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

        fabAnimator?.cancel()
        removePillWindow()
        view.visibility = View.VISIBLE
        val (screenWidth, _) = getScreenDimensions()
        val targetX = getEdgeX(screenWidth)

        if (animated) {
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
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onEnd?.invoke()
                }
            })
        }
        fabAnimator = animator
        animator.start()
    }

    /* -------------------- Docked Pill Window -------------------- */

    @SuppressLint("ClickableViewAccessibility")
    private fun showPill() {
        if (!settings.isStickToEdge()) return
        if (pillView != null) {
            pillView?.alpha = 1.0f
            return
        }

        val pillWidth = (settings.getPillTouchWidth() * density).roundToInt()
        val pillHeight = (settings.getPillHeight() * density).roundToInt()
        val (screenWidth, _) = getScreenDimensions()

        val targetX = if (isOnRight) screenWidth - pillWidth else 0
        val targetY = fabY + (fabSizePx - pillHeight) / 2

        pillView = SideKickView(this).apply {
            onRight = this@SidekickService.isOnRight
            listener = object : GestureListener {
                override fun onSingleTap() {
                    if (settings.isHaptic()) {
                        SidekickHaptics.openClick(this@SidekickService)
                    }
                    removePillWindow()
                    unstashFab(animated = false)
                    expandMenu()
                }

                override fun onFlickStart() {
                    if (isExpanded) return
                    pillView?.alpha = 0f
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

        pillParams = createOverlayParams(pillWidth, pillHeight).apply {
            x = targetX
            y = targetY
        }

        addViewSafe(pillView ?: return, pillParams ?: return)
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

    private fun executeGestureAction(gestureName: String) {
        val action = settings.getGestureAction(gestureName) ?: return
        if (settings.isHaptic()) {
            SidekickHaptics.commit(this)
        }
        actionDispatcher.execute(action)
        resetInactivityTimer()
    }

    /* -------------------- Radial Menu Window -------------------- */

    private fun expandMenu(isFlick: Boolean = false) {
        if (isExpanded) return
        isExpanded = true
        fabView?.setExpanded(true)
        stopInactivityTimer()
        if (settings.isHaptic()) {
            SidekickHaptics.openClick(this)
        }

        val (screenWidth, screenHeight) = getScreenDimensions()
        val actualFabX = getEdgeX(screenWidth)

        val radiusPx = (settings.getMenuRadius() * density).toInt()
        val buttonSizePx = (settings.getMenuButtonSize() * density).toInt()
        val maxReach = radiusPx + buttonSizePx + (36 * density).toInt()

        val menuWidth = (maxReach + fabSizePx).coerceAtMost(screenWidth)
        val menuHeight = (2 * maxReach + fabSizePx).coerceAtMost(screenHeight)

        val windowX = if (isOnRight) screenWidth - menuWidth else 0
        val windowY = (fabY + fabSizePx / 2 - menuHeight / 2).coerceIn(0, (screenHeight - menuHeight).coerceAtLeast(0))

        val localFabX = actualFabX - windowX
        val localFabY = fabY - windowY

        val actionList = settings.getSlotActions()

        menuView = FloatPanelView(
            context = this,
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
                resetInactivityTimer()
            },
            onActionClicked = { action ->
                collapseMenu()
                actionDispatcher.execute(action)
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

        addViewSafe(menuView ?: return, menuParams ?: return)
        menuView?.animateExpand(isFast = isFlick)
    }

    private fun collapseMenu() {
        if (!isExpanded) return
        isExpanded = false
        fabView?.setExpanded(false)
        pillView?.alpha = 1.0f

        menuParams?.let { params ->
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            updateViewLayoutSafe(menuView ?: return@let, params)
        }

        menuView?.animateCollapse()
    }

    private fun removeMenuWindow() {
        menuView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            menuView = null
        }
        menuParams = null
    }

    /* -------------------- Window Management Helpers -------------------- */

    private fun createOverlayParams(width: Int, height: Int): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            width,
            height,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
    }

    private fun addViewSafe(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {}
    }

    private fun updateViewLayoutSafe(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {}
    }

    private fun getEdgeX(screenWidth: Int): Int {
        return if (isOnRight) screenWidth - fabSizePx - edgePaddingPx else edgePaddingPx
    }

    private fun getScreenDimensions(): Pair<Int, Int> {
        val metrics = resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun recalculatePosition() {
        val (screenWidth, screenHeight) = getScreenDimensions()
        fabX = getEdgeX(screenWidth)
        fabY = (screenHeight * settings.getPositionYRatio()).roundToInt().coerceIn(100, screenHeight - 200)

        fabParams?.let {
            it.x = fabX
            it.y = fabY
            updateViewLayoutSafe(fabView ?: return, it)
        }
    }

    private fun resetInactivityTimer() {
        handler.removeCallbacks(stashRunnable)
        if (settings.isStickToEdge() && !isExpanded) {
            handler.postDelayed(stashRunnable, settings.getStashDelay())
        }
    }

    private fun stopInactivityTimer() {
        handler.removeCallbacks(stashRunnable)
    }
}
