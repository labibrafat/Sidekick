// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.services.handlers

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityWindowInfo
import kotlin.math.roundToInt

internal class OverlayWindowHelper(
    private val service: AccessibilityService,
    private val windowManager: WindowManager,
) {
    companion object {
        private const val TAG = "OverlayWindowHelper"
    }

    fun getScreenDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            val display = windowManager.defaultDisplay
            if (display != null) {
                @Suppress("DEPRECATION")
                display.getRealMetrics(dm)
                dm.widthPixels to dm.heightPixels
            } else {
                val resDm = service.resources.displayMetrics
                resDm.widthPixels to resDm.heightPixels
            }
        }
    }

    @SuppressLint("RtlHardcoded")
    fun createOverlayParams(width: Int, height: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams().apply {
            this.width = width
            this.height = height
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            format = PixelFormat.TRANSLUCENT
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
            gravity = Gravity.TOP or Gravity.LEFT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    fun addViewSafe(
        view: View,
        params: WindowManager.LayoutParams,
        onBadToken: () -> Unit,
        onSuccess: () -> Unit,
    ): Boolean {
        return try {
            windowManager.addView(view, params)
            onSuccess()
            true
        } catch (e: WindowManager.BadTokenException) {
            Log.w(TAG, "BadTokenException adding overlay window", e)
            onBadToken()
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add window", e)
            false
        }
    }

    fun updateViewLayoutSafe(view: View, params: ViewGroup.LayoutParams?) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {}
    }

    fun removeViewSafe(view: View) {
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {}
    }

    fun clampX(x: Int, screenWidth: Int, fabSizePx: Int): Int {
        val maxX = (screenWidth - fabSizePx).coerceAtLeast(0)
        return x.coerceIn(0, maxX)
    }

    fun clampY(
        y: Int,
        screenHeight: Int,
        fabSizePx: Int,
        topBoundary: Int,
        bottomBoundary: Int,
    ): Int {
        val maxY = (screenHeight - fabSizePx - bottomBoundary).coerceAtLeast(0)
        val minY = topBoundary.coerceAtMost(maxY)
        return y.coerceIn(minY, maxY)
    }

    fun computeKeyboardTopPx(
        screenWidth: Int,
        screenHeight: Int,
        isOnRight: Boolean,
        density: Float,
    ): Int? {
        val minKeyboardHeight = (60f * density).roundToInt()
        val windowsList = runCatching { service.windows }.getOrNull() ?: return null
        val rect = Rect()
        var bestTop: Int? = null
        for (window in windowsList) {
            if (window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                window.getBoundsInScreen(rect)
                if (rect.height() >= minKeyboardHeight && rect.top > 0 && rect.top < screenHeight) {
                    // Skip floating keyboards parked purely on the opposite horizontal side of the screen.
                    val overlapsSide = if (isOnRight) rect.right >= screenWidth * 0.45f else rect.left <= screenWidth * 0.55f
                    if (!overlapsSide) continue
                    bestTop = if (bestTop == null) rect.top else minOf(bestTop, rect.top)
                }
            }
        }
        return bestTop
    }
}
