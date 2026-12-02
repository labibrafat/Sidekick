// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.Collections
import java.util.WeakHashMap

object AppIconUtil {
    enum class ThemedMode { MONO, DUO }

    data class AppDisplayMeta(
        val label: String,
        val icon: ImageBitmap,
    )

    private const val MAX_MONO_CACHE_ENTRIES = 64
    private const val MAX_ROW_META_CACHE_ENTRIES = 96

    private val themedModes = Collections.synchronizedMap(WeakHashMap<Bitmap, ThemedMode>())
    private val monoBitmapCache = LruCache<String, Bitmap>(MAX_MONO_CACHE_ENTRIES)
    private val rowMetaCache = LruCache<String, AppDisplayMeta>(MAX_ROW_META_CACHE_ENTRIES)

    fun themedMode(bitmap: Bitmap): ThemedMode? = themedModes[bitmap]

    fun loadAppDisplayMeta(context: Context, packageName: String): AppDisplayMeta? {
        if (packageName.isBlank()) return null
        rowMetaCache.get(packageName)?.let { return it }
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val label = pm.getApplicationLabel(appInfo).toString()
            val drawable = pm.getApplicationIcon(appInfo)
            val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(256) else 128
            val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(256) else 128
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            AppDisplayMeta(label = label, icon = bmp.asImageBitmap()).also {
                rowMetaCache.put(packageName, it)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun monochromeAppIcon(context: Context, packageName: String): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        monoBitmapCache.get(packageName)?.let { cached ->
            if (!cached.isRecycled) return cached
            monoBitmapCache.remove(packageName)
        }
        val pm = context.packageManager
        val icon = runCatching { pm.getApplicationIcon(packageName) }.getOrNull() ?: return null
        val adaptive = monochromeCandidate(pm, packageName, icon) ?: return null
        val bmp = (themed(context, adaptive) as? BitmapDrawable)?.bitmap
        if (bmp != null) {
            monoBitmapCache.put(packageName, bmp)
        }
        return bmp
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun monochromeCandidate(pm: PackageManager, packageName: String, icon: Drawable): Drawable? {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        val candidates = listOf(icon) + (
            try {
                pm.queryIntentActivities(launcher, 0).mapNotNull { runCatching { it.loadIcon(pm) }.getOrNull() }
            } catch (_: Exception) {
                emptyList()
            }
        )
        return candidates.firstOrNull { (it as? AdaptiveIconDrawable)?.monochrome != null }
    }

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
        if (bitmap != full) {
            full.recycle()
        }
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
