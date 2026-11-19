/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities - App Icons
 * File: AppIconUtil.kt
 * Description: Helper methods for resolving application monochrome and adaptive icons.
 */

package com.labibrafat.sidekick.utils

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build

object AppIconUtil {
    fun monochromeAppIcon(context: Context, packageName: String): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val pm = context.packageManager
        val icon = runCatching { pm.getApplicationIcon(packageName) }.getOrNull() ?: return null
        val adaptive = monochromeCandidate(pm, packageName, icon) ?: return null
        return (themed(context, adaptive) as? BitmapDrawable)?.bitmap
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun monochromeCandidate(pm: PackageManager, packageName: String, icon: Drawable): Drawable? {
        val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        val candidates = listOf(icon) + (
            try {
                pm.queryIntentActivities(launcher, 0).mapNotNull { runCatching { it.loadIcon(pm) }.getOrNull() }
            } catch (_: Exception) {
                emptyList()
            }
        )
        return candidates.firstOrNull { (it as? AdaptiveIconDrawable)?.monochrome != null }
    }

    enum class ThemedMode { MONO, DUO }

    private val themedModes = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Bitmap, ThemedMode>())

    fun themedMode(bitmap: Bitmap): ThemedMode? = themedModes[bitmap]

    private fun themed(context: Context, icon: Drawable): Drawable? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val adaptive = icon as? AdaptiveIconDrawable
        val monochrome = (adaptive?.monochrome ?: adaptive?.foreground)?.mutate() ?: return duotone(context, icon)
        monochrome.setTint(android.graphics.Color.WHITE)
        val canvasSize = 432
        val full = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888)
        monochrome.setBounds(0, 0, canvasSize, canvasSize)
        monochrome.draw(Canvas(full))
        val start = canvasSize * SAFE_ZONE_START / ADAPTIVE_SIZE
        val side = canvasSize * (SAFE_ZONE_END - SAFE_ZONE_START) / ADAPTIVE_SIZE
        val bitmap = Bitmap.createBitmap(full, start, start, side, side)
        themedModes[bitmap] = ThemedMode.MONO
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun duotone(context: Context, icon: Drawable): Drawable {
        val gray =
            ColorMatrix(
                floatArrayOf(
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0.213f, 0.715f, 0.072f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        val size = 216
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val drawable = icon.constantState?.newDrawable()?.mutate() ?: icon.mutate()
        drawable.colorFilter = ColorMatrixColorFilter(gray)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        themedModes[bitmap] = ThemedMode.DUO
        return BitmapDrawable(context.resources, bitmap)
    }

    private const val ADAPTIVE_SIZE = 108
    private const val SAFE_ZONE_START = 21
    private const val SAFE_ZONE_END = 87
}
