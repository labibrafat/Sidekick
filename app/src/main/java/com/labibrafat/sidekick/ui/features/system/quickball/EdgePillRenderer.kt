/*
 * Copyright (c) 2026 sameerasw.com / Labib Rafat
 * License: MIT License
 */

package com.labibrafat.sidekick.ui.features.system.quickball

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.roundToInt

/**
 * Shared Canvas renderer for all edge pill styles used by both SideKickView and Compose previews.
 * Draws outer contrast halos cleanly around the pill silhouette without muddying translucent fills.
 */
class EdgePillRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val clearStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private val path = Path()
    private val rimPath = Path()
    private val rect = RectF()
    private val haloRect = RectF()

    private var cachedBladeKey = 0L
    private var cachedBladeShader: LinearGradient? = null

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        density: Float,
        style: QuickBallPillStyle,
        onRight: Boolean,
        colors: QuickBallColors,
        alphaFraction: Float,
        strokeWidthPx: Float,
        edgeOffsetPx: Float,
        borderWidthPx: Float,
        pressProgress: Float = 0f,
    ) {
        if (width <= 0f || height <= 0f) return

        val clampedAlpha = alphaFraction.coerceIn(0.15f, 1f)
        val alphaInt = (clampedAlpha * 255).roundToInt().coerceIn(0, 255)
        val coreColor = colors.pillColor
        val fillColor = withAlpha(coreColor, alphaInt)

        val hasCustomRim = Color.alpha(colors.pillBorderColor) > 0
        val rimWidth = when {
            borderWidthPx > 0f -> borderWidthPx
            hasCustomRim -> 1.4f * density
            else -> 0f
        }
        val rimColor = if (hasCustomRim) {
            val scaled = ((Color.alpha(colors.pillBorderColor) / 255f) * clampedAlpha * 255).roundToInt()
            withAlpha(colors.pillBorderColor, scaled)
        } else {
            withAlpha(colors.borderColor, alphaInt)
        }

        val isBrightCore = QuickBallTheme.relativeLuminance(coreColor or 0xFF000000.toInt()) > 0.72
        fun sheenColor(lightAlpha: Float, darkAlpha: Float = lightAlpha * 0.45f): Int {
            return if (isBrightCore) {
                withAlpha(Color.BLACK, (alphaInt * darkAlpha).roundToInt())
            } else {
                withAlpha(Color.WHITE, (alphaInt * lightAlpha).roundToInt())
            }
        }

        val pressBoost = 1f + pressProgress.coerceIn(0f, 1f) * 0.14f
        val bezelX = if (onRight) width else 0f
        val inward = if (onRight) -1f else 1f
        val isFlushEdge = edgeOffsetPx <= 1f * density
        fun insetX(dist: Float): Float = bezelX + inward * dist

        when (style) {
            QuickBallPillStyle.MIUI_ARC -> {
                val edgePad = if (rimWidth > 0f) maxOf(edgeOffsetPx, rimWidth) else edgeOffsetPx
                val baseX = insetX(edgePad + strokeWidthPx * 0.5f)
                val curveX = insetX(edgePad + maxOf(10f * density, strokeWidthPx * 2.2f) * pressBoost)
                val topY = height * 0.08f
                val botY = height * 0.92f
                path.reset()
                path.moveTo(baseX, topY)
                path.quadTo(curveX, height * 0.5f, baseX, botY)

                drawStrokedPathWithHalo(canvas, path, strokeWidthPx, fillColor, rimWidth, rimColor)
            }

            QuickBallPillStyle.HYPEROS_NOTCH -> {
                val edge = insetX(edgeOffsetPx)
                val peak = insetX(edgeOffsetPx + (strokeWidthPx * 2.7f).coerceIn(10f * density, 16f * density) * pressBoost)
                val topY = height * 0.06f
                val botY = height * 0.94f
                val midY = height * 0.5f
                path.reset()
                path.moveTo(edge, topY)
                path.cubicTo(edge, height * 0.25f, peak, height * 0.26f, peak, midY)
                path.cubicTo(peak, height * 0.74f, edge, height * 0.75f, edge, botY)
                rimPath.set(path)
                path.close()

                drawFilledPathWithHalo(
                    canvas = canvas,
                    shapePath = path,
                    fillColor = fillColor,
                    rimWidth = rimWidth,
                    rimColor = rimColor,
                    rimPath = if (isFlushEdge) rimPath else path,
                )

                detailPaint.style = Paint.Style.STROKE
                detailPaint.strokeWidth = 1.1f * density
                detailPaint.color = sheenColor(0.42f)
                val innerPeak = insetX(edgeOffsetPx + (strokeWidthPx * 2.1f).coerceIn(8f * density, 13f * density) * pressBoost)
                path.reset()
                path.moveTo(edge, height * 0.2f)
                path.quadTo(innerPeak, midY, edge, height * 0.8f)
                canvas.drawPath(path, detailPaint)
            }

            QuickBallPillStyle.SAMSUNG_EDGE -> {
                val baseDist = if (!isFlushEdge) edgeOffsetPx else 0f
                val edge = insetX(baseDist)
                val tabW = (strokeWidthPx * 2.1f).coerceIn(9.5f * density, 15f * density) * pressBoost
                val face = insetX(baseDist + tabW)
                val shoulderTop = height * 0.08f
                val bodyTop = height * 0.23f
                val bodyBot = height * 0.77f
                val shoulderBot = height * 0.92f

                if (!isFlushEdge) {
                    setHorizontalRect(insetX(baseDist), face, bodyTop, bodyBot)
                    drawRoundRectWithHalo(canvas, rect, 5f * density, fillColor, rimWidth, rimColor)
                } else {
                    path.reset()
                    path.moveTo(edge, shoulderTop)
                    path.cubicTo(edge, shoulderTop + (bodyTop - shoulderTop) * 0.6f, face, bodyTop - 4f * density, face, bodyTop)
                    path.lineTo(face, bodyBot)
                    path.cubicTo(face, bodyBot + 4f * density, edge, shoulderBot - (shoulderBot - bodyBot) * 0.6f, edge, shoulderBot)
                    rimPath.set(path)
                    path.close()
                    drawFilledPathWithHalo(canvas, path, fillColor, rimWidth, rimColor, rimPath = rimPath)
                }

                val cx = (edge + face) / 2f
                val cy = height * 0.5f
                val chevW = 3.0f * density
                val chevH = 4.6f * density
                val glyphBase = QuickBallTheme.contrastingOnColor(coreColor)
                detailPaint.style = Paint.Style.STROKE
                detailPaint.strokeWidth = 1.7f * density
                detailPaint.color = withAlpha(glyphBase, alphaInt)
                path.reset()
                path.moveTo(cx - inward * (chevW / 2f), cy - chevH)
                path.lineTo(cx + inward * (chevW / 2f), cy)
                path.lineTo(cx - inward * (chevW / 2f), cy + chevH)
                canvas.drawPath(path, detailPaint)
            }

            QuickBallPillStyle.IOS_CAPSULE -> {
                val capW = (strokeWidthPx * 1.7f).coerceIn(6f * density, 10.5f * density) * pressBoost
                val capH = (height * 0.76f).coerceAtLeast(18f * density)
                val dist = maxOf(edgeOffsetPx, 2.5f * density)
                setHorizontalRect(insetX(dist), insetX(dist + capW), (height - capH) / 2f, (height + capH) / 2f)
                drawRoundRectWithHalo(canvas, rect, capW / 2f, fillColor, rimWidth, rimColor)

                detailPaint.style = Paint.Style.STROKE
                detailPaint.strokeWidth = 1.1f * density
                detailPaint.color = sheenColor(0.45f)
                val hiX = rect.centerX() - inward * (capW * 0.18f)
                canvas.drawLine(hiX, rect.top + capW * 0.55f, hiX, rect.bottom - capW * 0.55f, detailPaint)
            }

            QuickBallPillStyle.ONEPLUS_SLIDER -> {
                val tabW = (strokeWidthPx * 1.95f).coerceIn(8f * density, 13f * density) * pressBoost
                val tabH = (height * 0.78f).coerceAtLeast(20f * density)
                val dist = edgeOffsetPx + 0.5f * density
                setHorizontalRect(insetX(dist), insetX(dist + tabW), (height - tabH) / 2f, (height + tabH) / 2f)
                drawRoundRectWithHalo(canvas, rect, tabW * 0.42f, fillColor, rimWidth, rimColor)

                val spineBase = QuickBallTheme.contrastingOnColor(coreColor)
                val spineX = rect.centerX()
                detailPaint.style = Paint.Style.STROKE
                detailPaint.strokeWidth = 2.1f * density
                detailPaint.color = withAlpha(spineBase, alphaInt)
                canvas.drawLine(spineX, height * 0.5f - tabH * 0.24f, spineX, height * 0.5f + tabH * 0.24f, detailPaint)
            }

            QuickBallPillStyle.NOTHING_GLYPH -> {
                val barW = (strokeWidthPx * 1.08f).coerceIn(3.8f * density, 6f * density) * pressBoost
                val dist = maxOf(edgeOffsetPx, 2f * density)
                setHorizontalRect(insetX(dist), insetX(dist + barW), 0f, 0f)
                val mainH = (height * 0.34f).coerceAtLeast(10f * density)
                val pipS = barW * 1.1f
                val gap = 3.2f * density
                val cy = height * 0.5f
                val r = barW / 2f

                val glowW = maxOf(rimWidth, 1.5f * density)
                val glowColor = if (rimWidth > 0f) rimColor else withAlpha(coreColor, (alphaInt * 0.28f).roundToInt())

                rect.top = cy - mainH / 2f
                rect.bottom = cy + mainH / 2f
                drawRoundRectWithHalo(canvas, rect, r, fillColor, glowW, glowColor)

                rect.top = cy - mainH / 2f - gap - pipS
                rect.bottom = cy - mainH / 2f - gap
                drawRoundRectWithHalo(canvas, rect, r, fillColor, glowW, glowColor)

                rect.top = cy + mainH / 2f + gap
                rect.bottom = cy + mainH / 2f + gap + pipS
                drawRoundRectWithHalo(canvas, rect, r, fillColor, glowW, glowColor)
            }

            QuickBallPillStyle.CYBER_BLADE -> {
                val baseX = insetX(edgeOffsetPx + 0.5f * density)
                val tipX = insetX(edgeOffsetPx + (strokeWidthPx * 2.1f).coerceIn(7.5f * density, 12.5f * density) * pressBoost)
                val topY = height * 0.08f
                val botY = height * 0.92f
                val midY = height * 0.5f

                path.reset()
                path.moveTo(baseX, topY)
                path.lineTo(tipX, midY - height * 0.14f)
                path.lineTo(tipX, midY + height * 0.14f)
                path.lineTo(baseX, botY)
                rimPath.set(path)
                path.close()

                val rim = maxOf(rimWidth, 1.5f * density)
                val rimPaintColor = if (rimWidth > 0f) rimColor else withAlpha(coreColor, (alphaInt * 0.3f).roundToInt())
                val activeRimPath = if (isFlushEdge) rimPath else path

                val key = (coreColor.toLong() shl 32) xor (height.roundToInt().toLong() shl 16) xor alphaInt.toLong()
                if (cachedBladeShader == null || cachedBladeKey != key) {
                    cachedBladeKey = key
                    val tipAlphaColor = withAlpha(coreColor, (alphaInt * 0.45f).roundToInt())
                    val coreBright = withAlpha(QuickBallTheme.blendArgb(coreColor, Color.WHITE, 0.35f), alphaInt)
                    cachedBladeShader = LinearGradient(
                        0f, topY, 0f, botY,
                        intArrayOf(tipAlphaColor, coreBright, tipAlphaColor),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }

                path.computeBounds(haloRect, true)
                val m = rim + 2f * density
                val save = canvas.saveLayer(haloRect.left - m, haloRect.top - m, haloRect.right + m, haloRect.bottom + m, null)
                strokePaint.color = rimPaintColor
                strokePaint.strokeWidth = rim * 2f
                canvas.drawPath(activeRimPath, strokePaint)
                canvas.drawPath(path, clearPaint)
                fillPaint.shader = cachedBladeShader
                canvas.drawPath(path, fillPaint)
                fillPaint.shader = null
                canvas.restoreToCount(save)
            }

            QuickBallPillStyle.DUAL_WAVE -> {
                val edgePad = if (rimWidth > 0f) maxOf(edgeOffsetPx, rimWidth) else edgeOffsetPx
                val offset1 = edgePad + strokeWidthPx * 0.6f
                val offset2 = offset1 + maxOf(3.8f * density, strokeWidthPx * 1.1f) * pressBoost
                val peak1 = offset1 + maxOf(6.5f * density, strokeWidthPx * 1.6f) * pressBoost
                val peak2 = offset2 + maxOf(4.8f * density, strokeWidthPx * 1.2f) * pressBoost

                path.reset()
                path.moveTo(insetX(offset2), height * 0.2f)
                path.quadTo(insetX(peak2), height * 0.5f, insetX(offset2), height * 0.8f)
                drawStrokedPathWithHalo(
                    canvas = canvas,
                    shapePath = path,
                    strokeWidth = strokeWidthPx * 0.72f,
                    strokeColor = withAlpha(coreColor, (alphaInt * 0.52f).roundToInt()),
                    rimWidth = rimWidth * 0.7f,
                    rimColor = rimColor,
                )

                path.reset()
                path.moveTo(insetX(offset1), height * 0.1f)
                path.quadTo(insetX(peak1), height * 0.5f, insetX(offset1), height * 0.9f)
                drawStrokedPathWithHalo(canvas, path, strokeWidthPx, fillColor, rimWidth, rimColor)
            }

            QuickBallPillStyle.CRYSTAL_PRISM -> {
                val edge = insetX(edgeOffsetPx)
                val tabW = (strokeWidthPx * 2.2f).coerceIn(9f * density, 14f * density) * pressBoost
                val face = insetX(edgeOffsetPx + tabW)
                val outerTop = height * 0.14f
                val innerTop = height * 0.28f
                val innerBot = height * 0.72f
                val outerBot = height * 0.86f

                path.reset()
                path.moveTo(edge, outerTop)
                path.lineTo(face, innerTop)
                path.lineTo(face, innerBot)
                path.lineTo(edge, outerBot)
                rimPath.set(path)
                path.close()
                drawFilledPathWithHalo(
                    canvas = canvas,
                    shapePath = path,
                    fillColor = fillColor,
                    rimWidth = rimWidth,
                    rimColor = rimColor,
                    rimPath = if (isFlushEdge) rimPath else path,
                )

                detailPaint.style = Paint.Style.FILL
                detailPaint.color = sheenColor(0.26f, darkAlpha = 0.12f)
                path.reset()
                path.moveTo(edge, outerTop)
                path.lineTo(face, innerTop)
                path.lineTo(edge, height * 0.44f)
                path.close()
                canvas.drawPath(path, detailPaint)
            }

            QuickBallPillStyle.ANDROID_BAR -> {
                val barW = (strokeWidthPx * 1.18f).coerceIn(4.2f * density, 7f * density) * pressBoost
                val barH = (height * 0.68f).coerceAtLeast(16f * density)
                val dist = maxOf(edgeOffsetPx, 2f * density)
                setHorizontalRect(insetX(dist), insetX(dist + barW), (height - barH) / 2f, (height + barH) / 2f)
                val effectiveRim = if (rimWidth > 0f) rimWidth else 1.2f * density
                val effectiveRimColor = if (rimWidth > 0f) rimColor else withAlpha(Color.BLACK, (alphaInt * 0.22f).roundToInt())
                drawRoundRectWithHalo(canvas, rect, barW / 2f, fillColor, effectiveRim, effectiveRimColor)

                detailPaint.style = Paint.Style.STROKE
                detailPaint.strokeWidth = 0.9f * density
                detailPaint.color = sheenColor(0.35f)
                val cx = rect.centerX()
                canvas.drawLine(cx, rect.top + barW * 0.7f, cx, rect.bottom - barW * 0.7f, detailPaint)
            }

            QuickBallPillStyle.MINIMAL_DOT -> {
                val radius = ((strokeWidthPx * 1.35f).coerceIn(6.5f * density, 10.5f * density)) * pressBoost
                val cy = height * 0.5f
                val cx = if (!isFlushEdge) insetX(edgeOffsetPx + radius) else bezelX

                detailPaint.style = Paint.Style.STROKE
                detailPaint.strokeWidth = 1.2f * density
                detailPaint.color = withAlpha(coreColor, (alphaInt * 0.34f).roundToInt())
                canvas.drawCircle(cx, cy, radius + 2.8f * density, detailPaint)

                val needsLayer = rimWidth > 0f && alphaInt < 255
                val outerR = radius + rimWidth + 2f
                val save = if (needsLayer) {
                    canvas.saveLayer(cx - outerR, cy - outerR, cx + outerR, cy + outerR, null)
                } else {
                    -1
                }
                if (rimWidth > 0f) {
                    fillPaint.color = rimColor
                    canvas.drawCircle(cx, cy, radius + rimWidth, fillPaint)
                    if (needsLayer) {
                        canvas.drawCircle(cx, cy, radius, clearPaint)
                    }
                }
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, radius, fillPaint)
                if (save >= 0) canvas.restoreToCount(save)

                detailPaint.style = Paint.Style.FILL
                detailPaint.color = sheenColor(0.48f)
                canvas.drawCircle(cx + inward * radius * 0.25f, cy - radius * 0.28f, radius * 0.26f, detailPaint)
            }
        }
    }

    private fun setHorizontalRect(x1: Float, x2: Float, top: Float, bottom: Float) {
        rect.set(minOf(x1, x2), top, maxOf(x1, x2), bottom)
    }

    private fun drawRoundRectWithHalo(
        canvas: Canvas,
        bounds: RectF,
        radius: Float,
        fillColor: Int,
        rimWidth: Float,
        rimColor: Int,
    ) {
        val needsLayer = rimWidth > 0f && Color.alpha(fillColor) < 255
        val save = if (needsLayer) {
            val m = rimWidth + 3f
            canvas.saveLayer(bounds.left - m, bounds.top - m, bounds.right + m, bounds.bottom + m, null)
        } else {
            -1
        }
        if (rimWidth > 0f) {
            haloRect.set(bounds.left - rimWidth, bounds.top - rimWidth, bounds.right + rimWidth, bounds.bottom + rimWidth)
            fillPaint.color = rimColor
            canvas.drawRoundRect(haloRect, radius + rimWidth, radius + rimWidth, fillPaint)
            if (needsLayer) {
                canvas.drawRoundRect(bounds, radius, radius, clearPaint)
            }
        }
        fillPaint.color = fillColor
        canvas.drawRoundRect(bounds, radius, radius, fillPaint)
        if (save >= 0) canvas.restoreToCount(save)
    }

    private fun drawFilledPathWithHalo(
        canvas: Canvas,
        shapePath: Path,
        fillColor: Int,
        rimWidth: Float,
        rimColor: Int,
        rimPath: Path = shapePath,
    ) {
        val needsLayer = rimWidth > 0f && Color.alpha(fillColor) < 255
        val save = if (needsLayer) {
            shapePath.computeBounds(haloRect, true)
            val m = rimWidth + 3f
            canvas.saveLayer(haloRect.left - m, haloRect.top - m, haloRect.right + m, haloRect.bottom + m, null)
        } else {
            -1
        }
        if (rimWidth > 0f) {
            strokePaint.color = rimColor
            strokePaint.strokeWidth = rimWidth * 2f
            canvas.drawPath(rimPath, strokePaint)
            if (needsLayer) {
                canvas.drawPath(shapePath, clearPaint)
            }
        }
        fillPaint.color = fillColor
        canvas.drawPath(shapePath, fillPaint)
        if (save >= 0) canvas.restoreToCount(save)
    }

    private fun drawStrokedPathWithHalo(
        canvas: Canvas,
        shapePath: Path,
        strokeWidth: Float,
        strokeColor: Int,
        rimWidth: Float,
        rimColor: Int,
    ) {
        val needsLayer = rimWidth > 0f && Color.alpha(strokeColor) < 255
        val save = if (needsLayer) {
            shapePath.computeBounds(haloRect, true)
            val m = strokeWidth * 0.5f + rimWidth + 3f
            canvas.saveLayer(haloRect.left - m, haloRect.top - m, haloRect.right + m, haloRect.bottom + m, null)
        } else {
            -1
        }
        if (rimWidth > 0f) {
            strokePaint.color = rimColor
            strokePaint.strokeWidth = strokeWidth + rimWidth * 2f
            canvas.drawPath(shapePath, strokePaint)
            if (needsLayer) {
                clearStrokePaint.strokeWidth = strokeWidth
                canvas.drawPath(shapePath, clearStrokePaint)
            }
        }
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = strokeWidth
        canvas.drawPath(shapePath, strokePaint)
        if (save >= 0) canvas.restoreToCount(save)
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        (argb and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}
