// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.services.SidekickService
import kotlin.math.roundToInt

object QuickBallHud {

    private var hudView: LinearLayout? = null
    private var iconView: ImageView? = null
    private var textView: TextView? = null
    private var windowManager: WindowManager? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())
    private var dismissRunnable: Runnable? = null
    private var isDismissing = false
    private var showToken: Long = 0L

    fun currentToken(): Long = showToken

    fun show(
        context: Context,
        action: Action,
        customMessage: String? = null,
        @DrawableRes customIcon: Int? = null,
        requiredToken: Long? = null,
    ) {
        if (requiredToken != null && requiredToken != showToken) return
        val settings = SettingsRepository(context)
        if (!settings.isQuickBallActionHudEnabled()) return

        var appDrawable: Drawable? = null
        if (customIcon == null && action is Action.OpenApp && action.packageName.isNotBlank()) {
            appDrawable = runCatching { context.packageManager.getApplicationIcon(action.packageName) }.getOrNull()
        }

        val iconRes = customIcon ?: run {
            val iconPack = QuickBallIconPack.fromName(settings.getQuickBallIconPack())
            QuickBallIconResolver.resolveIcon(action, iconPack)
        }
        val label = customMessage ?: runCatching {
            if (action is Action.OpenApp && action.packageName.isNotBlank()) {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(action.packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            } else {
                context.getString(action.title)
            }
        }.getOrDefault("")

        showInternal(context, iconRes, appDrawable, label)
    }

    fun nextToken(): Long = ++showToken

    @SuppressLint("ClickableViewAccessibility")
    private fun showInternal(
        context: Context,
        @DrawableRes iconRes: Int,
        appDrawable: Drawable?,
        message: String,
    ) {
        val hostContext = SidekickService.instance ?: context
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { showInternal(hostContext, iconRes, appDrawable, message) }
            return
        }

        showToken++
        dismissRunnable?.let { handler.removeCallbacks(it) }
        if (hudView != null && hudView?.context !== hostContext) {
            clearViewsSync()
        }
        val wm = windowManager ?: (hostContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).also {
            windowManager = it
        }

        val settings = SettingsRepository(hostContext)
        val density = hostContext.resources.displayMetrics.density
        val colors = QuickBallTheme.resolveColors(hostContext, settings)

        val pillBg = (colors.surfaceColor and 0x00FFFFFF) or (0xF2 shl 24)
        val fgColor = QuickBallTheme.ensureContrastForeground(colors.contentColor, colors.surfaceColor, minContrast = 4.5)

        val view = hudView ?: LinearLayout(hostContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = 10f * density
            outlineProvider = ViewOutlineProvider.BACKGROUND

            val padH = (16f * density).roundToInt()
            val padV = (9f * density).roundToInt()
            setPadding(padH, padV, padH, padV)

            val iv = ImageView(hostContext).apply {
                val size = (24f * density).roundToInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (10f * density).roundToInt()
                }
            }
            iconView = iv
            addView(iv)

            val tv = TextView(hostContext).apply {
                textSize = 14f
                setTextColor(fgColor)
                gravity = Gravity.CENTER_VERTICAL
                includeFontPadding = false
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                maxWidth = (220f * density).roundToInt()
            }
            textView = tv
            addView(tv)

            hudView = this
        }

        view.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24f * density
            setColor(pillBg)
            if (settings.isQuickBallBorderEnabled()) {
                val borderWidthPx = (settings.getQuickBallBorderWidth() * density).roundToInt()
                if (borderWidthPx > 0) {
                    setStroke(borderWidthPx, colors.borderColor)
                }
            }
        }

        iconView?.apply {
            if (appDrawable != null) {
                clearColorFilter()
                val plateFill = QuickBallTheme.blendArgb(
                    colors.surfaceColor or 0xFF000000.toInt(),
                    QuickBallTheme.contrastingOnColor(colors.surfaceColor),
                    0.16f,
                )
                val pad = (2f * density).roundToInt()
                setPadding(pad, pad, pad, pad)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(plateFill)
                }
                setImageDrawable(appDrawable)
            } else {
                setPadding(0, 0, 0, 0)
                background = null
                setImageResource(iconRes)
                setColorFilter(fgColor)
            }
        }
        textView?.apply {
            text = message
            setTextColor(fgColor)
        }

        val isLandscape = hostContext.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val targetY = ((if (isLandscape) 24f else 64f) * density).roundToInt()
        val params = layoutParams ?: WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            format = PixelFormat.TRANSLUCENT
            width = WindowManager.LayoutParams.WRAP_CONTENT
            height = WindowManager.LayoutParams.WRAP_CONTENT
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            layoutParams = this
        }
        params.y = targetY

        if (view.parent == null) {
            view.animate().setListener(null)
            view.animate().cancel()
            try {
                wm.addView(view, params)
            } catch (e: Exception) {
                android.util.Log.e("QuickBallHud", "Failed to add HUD view", e)
                clearViewsSync()
                return
            }

            view.alpha = 0f
            view.translationY = -30f * density
            view.scaleX = 0.92f
            view.scaleY = 0.92f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .setInterpolator(OvershootInterpolator(0.85f))
                .setListener(null)
                .start()
        } else {
            runCatching { wm.updateViewLayout(view, params) }
            view.animate().setListener(null)
            view.animate().cancel()
            view.alpha = 1f
            view.translationY = 0f
            view.scaleX = 1.05f
            view.scaleY = 1.05f
            view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(160L)
                .setListener(null)
                .start()
        }

        isDismissing = false
        val displayDuration = settings.getQuickBallActionHudDuration().coerceIn(500L, 10000L)
        val dismiss = Runnable {
            if (isDismissing) return@Runnable
            isDismissing = true
            view.animate().setListener(null)
            view.animate().cancel()
            view.animate()
                .alpha(0f)
                .translationY(-24f * density)
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(180L)
                .setInterpolator(DecelerateInterpolator())
                .setListener(object : AnimatorListenerAdapter() {
                    private var cancelled = false

                    override fun onAnimationCancel(animation: Animator) {
                        cancelled = true
                        isDismissing = false
                    }

                    override fun onAnimationEnd(animation: Animator) {
                        isDismissing = false
                        if (cancelled) return
                        try {
                            if (view.parent != null) {
                                wm.removeView(view)
                            }
                        } catch (_: Exception) {}
                    }
                })
                .start()
        }
        dismissRunnable = dismiss
        handler.postDelayed(dismiss, displayDuration)
    }

    fun dismiss() {
        showToken++
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { clearViewsSync() }
            return
        }
        clearViewsSync()
    }

    private fun clearViewsSync() {
        dismissRunnable?.let { handler.removeCallbacks(it) }
        dismissRunnable = null
        isDismissing = false
        hudView?.let { view ->
            view.animate().setListener(null)
            view.animate().cancel()
            try {
                if (view.parent != null) {
                    windowManager?.removeView(view)
                }
            } catch (_: Exception) {}
        }
        hudView = null
        iconView = null
        textView = null
        layoutParams = null
        windowManager = null
    }
}
