// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.Gravity
import android.widget.ImageView
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

internal enum class OverlayShapeKind {
    CIRCLE,
    SQUIRCLE,
    DIAMOND,
    HEXAGON,
}

/**
 * Shared convex rounded polygon path builder used by both overlay Drawables and Drawable masks.
 */
internal fun buildRoundedPolygonPath(
    outPath: Path,
    cx: Float,
    cy: Float,
    radius: Float,
    sides: Int,
    startAngleDeg: Float,
    cornerRadiusRatio: Float,
) {
    outPath.reset()
    if (sides < 3 || radius <= 0f) return

    val xs = FloatArray(sides)
    val ys = FloatArray(sides)
    val stepRad = (2.0 * Math.PI) / sides
    val startRad = Math.toRadians(startAngleDeg.toDouble())
    for (i in 0 until sides) {
        val angle = startRad + stepRad * i
        xs[i] = cx + (cos(angle) * radius).toFloat()
        ys[i] = cy + (sin(angle) * radius).toFloat()
    }

    val clampedRatio = cornerRadiusRatio.coerceIn(0f, 0.42f)
    for (i in 0 until sides) {
        val prev = (i - 1 + sides) % sides
        val next = (i + 1) % sides

        val vxPrev = xs[prev] - xs[i]
        val vyPrev = ys[prev] - ys[i]
        val lenPrev = hypot(vxPrev, vyPrev).coerceAtLeast(1e-4f)

        val vxNext = xs[next] - xs[i]
        val vyNext = ys[next] - ys[i]
        val lenNext = hypot(vxNext, vyNext).coerceAtLeast(1e-4f)

        val d = min(lenPrev, lenNext) * clampedRatio
        val sx = xs[i] + (vxPrev / lenPrev) * d
        val sy = ys[i] + (vyPrev / lenPrev) * d
        val ex = xs[i] + (vxNext / lenNext) * d
        val ey = ys[i] + (vyNext / lenNext) * d

        if (i == 0) {
            outPath.moveTo(sx, sy)
        } else {
            outPath.lineTo(sx, sy)
        }
        outPath.quadTo(xs[i], ys[i], ex, ey)
    }
    outPath.close()
}

internal fun applyConvexOutline(
    outline: Outline,
    bounds: Rect,
    shape: OverlayShapeKind,
    path: Path,
    radiusScale: Float = 1f,
) {
    val w = bounds.width().toFloat()
    val h = bounds.height().toFloat()
    if (w <= 0f || h <= 0f) {
        outline.setEmpty()
        return
    }
    val cx = bounds.exactCenterX()
    val cy = bounds.exactCenterY()
    val halfW = (w / 2f) * radiusScale
    val halfH = (h / 2f) * radiusScale
    val left = (cx - halfW).toInt()
    val top = (cy - halfH).toInt()
    val right = (cx + halfW).toInt()
    val bottom = (cy + halfH).toInt()

    when (shape) {
        OverlayShapeKind.CIRCLE -> outline.setOval(left, top, right, bottom)
        OverlayShapeKind.SQUIRCLE -> outline.setRoundRect(left, top, right, bottom, min(halfW * 2f, halfH * 2f) * 0.28f)
        OverlayShapeKind.DIAMOND,
        OverlayShapeKind.HEXAGON -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                outline.setPath(path)
            } else {
                @Suppress("DEPRECATION")
                outline.setConvexPath(path)
            }
        }
    }
}

internal fun createRippleMaskDrawable(shape: OverlayShapeKind, scale: Float = 1f): Drawable =
    object : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val path = Path()
        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            if (w <= 0f || h <= 0f) return
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val r = (min(w, h) / 2f) * scale

            when (shape) {
                OverlayShapeKind.CIRCLE -> canvas.drawCircle(cx, cy, r, paint)
                OverlayShapeKind.SQUIRCLE -> {
                    rect.set(cx - r, cy - r, cx + r, cy + r)
                    val corner = (r * 2f) * 0.28f
                    canvas.drawRoundRect(rect, corner, corner, paint)
                }
                OverlayShapeKind.DIAMOND -> {
                    buildRoundedPolygonPath(path, cx, cy, r * 0.96f, sides = 4, startAngleDeg = -90f, cornerRadiusRatio = 0.22f)
                    canvas.drawPath(path, paint)
                }
                OverlayShapeKind.HEXAGON -> {
                    buildRoundedPolygonPath(path, cx, cy, r * 0.96f, sides = 6, startAngleDeg = -90f, cornerRadiusRatio = 0.16f)
                    canvas.drawPath(path, paint)
                }
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

internal fun createOverlayRippleForeground(
    shape: OverlayShapeKind?,
    maskScale: Float = 1f,
): RippleDrawable {
    val mask = if (shape != null) createRippleMaskDrawable(shape, maskScale) else null
    return RippleDrawable(ColorStateList.valueOf(Color.argb(56, 255, 255, 255)), null, mask)
}

internal fun shapeKindForBallStyle(style: QuickBallBallStyle): OverlayShapeKind = when (style) {
    QuickBallBallStyle.SQUIRCLE -> OverlayShapeKind.SQUIRCLE
    QuickBallBallStyle.DIAMOND -> OverlayShapeKind.DIAMOND
    QuickBallBallStyle.HEXAGON -> OverlayShapeKind.HEXAGON
    QuickBallBallStyle.CLASSIC,
    QuickBallBallStyle.OUTLINE,
    QuickBallBallStyle.NEON,
    QuickBallBallStyle.MINIMAL,
    QuickBallBallStyle.CONCENTRIC,
    QuickBallBallStyle.GLOSS_ORB,
    QuickBallBallStyle.DUOTONE_RING -> OverlayShapeKind.CIRCLE
}

internal fun shapeKindForShortcutStyle(style: QuickBallShortcutStyle): OverlayShapeKind? = when (style) {
    QuickBallShortcutStyle.SQUIRCLE_TILES -> OverlayShapeKind.SQUIRCLE
    QuickBallShortcutStyle.DIAMOND_TILES -> OverlayShapeKind.DIAMOND
    QuickBallShortcutStyle.FLOATING_ICON -> null
    QuickBallShortcutStyle.FULL_BLEED,
    QuickBallShortcutStyle.CONTAINER_FRAME,
    QuickBallShortcutStyle.MONOCHROME,
    QuickBallShortcutStyle.GLASS_RING,
    QuickBallShortcutStyle.SOLID_ACCENT -> OverlayShapeKind.CIRCLE
}

/**
 * Renders all 10 distinct QuickBall floating handle visual styles faithfully in native WindowManager views.
 */
class BallBadgeDrawable(
    private val style: QuickBallBallStyle,
    private val colors: QuickBallColors,
    private val borderWidthPx: Float,
    private val density: Float,
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val rect = RectF()
    private var glossShader: RadialGradient? = null

    private val shapeKind = shapeKindForBallStyle(style)
    private val fillColor = QuickBallTheme.resolveBallFillColor(colors, style)

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        val minDim = min(bounds.width(), bounds.height()).toFloat()
        val radius = minDim / 2f

        val polyRimHalf = maxOf(borderWidthPx, 1.4f * density) * 0.5f
        when (shapeKind) {
            OverlayShapeKind.DIAMOND -> {
                buildRoundedPolygonPath(
                    path,
                    cx,
                    cy,
                    (radius * 0.94f - polyRimHalf).coerceAtLeast(1f),
                    sides = 4,
                    startAngleDeg = -90f,
                    cornerRadiusRatio = 0.22f,
                )
            }
            OverlayShapeKind.HEXAGON -> {
                buildRoundedPolygonPath(
                    path,
                    cx,
                    cy,
                    (radius * 0.94f - polyRimHalf).coerceAtLeast(1f),
                    sides = 6,
                    startAngleDeg = -90f,
                    cornerRadiusRatio = 0.16f,
                )
            }
            else -> Unit
        }

        if (style == QuickBallBallStyle.GLOSS_ORB && radius > 0f) {
            val fillAlpha = Color.alpha(fillColor)
            val opaqueFill = fillColor or (0xFF shl 24)
            val topLight = (QuickBallTheme.blendArgb(opaqueFill, Color.WHITE, 0.34f) and 0x00FFFFFF) or (fillAlpha shl 24)
            val deepEdge = (QuickBallTheme.blendArgb(opaqueFill, Color.BLACK, 0.22f) and 0x00FFFFFF) or (fillAlpha shl 24)
            glossShader =
                RadialGradient(
                    cx - radius * 0.28f,
                    cy - radius * 0.30f,
                    radius * 1.25f,
                    intArrayOf(topLight, fillColor, deepEdge),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP,
                )
        } else {
            glossShader = null
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val minDim = min(b.width(), b.height()).toFloat()
        if (minDim <= 0f) return
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val fullRadius = minDim / 2f

        when (style) {
            QuickBallBallStyle.CLASSIC -> {
                val inset = borderWidthPx / 2f
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, (fullRadius - inset).coerceAtLeast(1f), fillPaint)
                drawBorderCircle(canvas, cx, cy, fullRadius - inset, borderWidthPx, colors.ballBorderColor)
            }

            QuickBallBallStyle.OUTLINE -> {
                val strokeW = maxOf(borderWidthPx, 2.2f * density)
                val r = (fullRadius - strokeW / 2f).coerceAtLeast(1f)
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, r, fillPaint)
                val outlineColor = if (borderWidthPx > 0f && colors.ballBorderColor != Color.TRANSPARENT) {
                    colors.ballBorderColor
                } else {
                    colors.accentColor
                }
                drawBorderCircle(canvas, cx, cy, r, strokeW, outlineColor)
                strokePaint.color = (Color.WHITE and 0x00FFFFFF) or (0x45 shl 24)
                strokePaint.strokeWidth = 1f * density
                rect.set(cx - r + strokeW, cy - r + strokeW, cx + r - strokeW, cy + r - strokeW)
                canvas.drawArc(rect, 210f, 110f, false, strokePaint)
            }

            QuickBallBallStyle.SQUIRCLE -> {
                val inset = borderWidthPx / 2f
                val r = fullRadius - inset
                rect.set(cx - r, cy - r, cx + r, cy + r)
                val corner = (r * 2f) * 0.28f
                fillPaint.color = fillColor
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
                if (borderWidthPx > 0f) {
                    strokePaint.color = colors.ballBorderColor
                    strokePaint.strokeWidth = borderWidthPx
                    canvas.drawRoundRect(rect, corner, corner, strokePaint)
                }
            }

            QuickBallBallStyle.NEON -> {
                val glowW = 4.5f * density
                val ringW = maxOf(borderWidthPx, 2f * density)
                val ringR = (fullRadius - glowW * 0.65f).coerceAtLeast(1f)
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, ringR, fillPaint)
                strokePaint.color = (colors.accentColor and 0x00FFFFFF) or (0x55 shl 24)
                strokePaint.strokeWidth = glowW
                canvas.drawCircle(cx, cy, ringR, strokePaint)
                drawBorderCircle(canvas, cx, cy, ringR, ringW, colors.accentColor)
            }

            QuickBallBallStyle.MINIMAL -> {
                val dotRadius = fullRadius * 0.72f
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, dotRadius, fillPaint)
                val strokeW = maxOf(borderWidthPx, 1f * density)
                val rimBase = if (borderWidthPx > 0f && colors.ballBorderColor != Color.TRANSPARENT) {
                    colors.ballBorderColor
                } else {
                    QuickBallTheme.contrastingOnColor(fillColor)
                }
                val rimColor = (rimBase and 0x00FFFFFF) or (0x66 shl 24)
                drawBorderCircle(canvas, cx, cy, dotRadius - strokeW / 2f, strokeW, rimColor)
            }

            QuickBallBallStyle.CONCENTRIC -> {
                val outerW = maxOf(borderWidthPx, 2.2f * density)
                val outerR = (fullRadius - outerW / 2f - 1f * density).coerceAtLeast(1f)
                fillPaint.color = (colors.accentColor and 0x00FFFFFF) or (0x24 shl 24)
                canvas.drawCircle(cx, cy, outerR, fillPaint)
                drawBorderCircle(canvas, cx, cy, outerR, outerW, colors.accentColor)
                val coreR = fullRadius * 0.66f
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, coreR, fillPaint)
            }

            QuickBallBallStyle.GLOSS_ORB -> {
                val inset = borderWidthPx / 2f
                val r = (fullRadius - inset).coerceAtLeast(1f)
                fillPaint.shader = glossShader
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, r, fillPaint)
                fillPaint.shader = null
                highlightPaint.color = (Color.WHITE and 0x00FFFFFF) or (0x52 shl 24)
                rect.set(cx - r * 0.56f, cy - r * 0.72f, cx + r * 0.36f, cy - r * 0.08f)
                canvas.drawOval(rect, highlightPaint)
                val rimStroke = maxOf(borderWidthPx, 1f * density)
                drawBorderCircle(
                    canvas,
                    cx,
                    cy,
                    r - rimStroke / 2f,
                    rimStroke,
                    (Color.WHITE and 0x00FFFFFF) or (0x4D shl 24),
                )
            }

            QuickBallBallStyle.DIAMOND,
            QuickBallBallStyle.HEXAGON -> {
                fillPaint.color = fillColor
                canvas.drawPath(path, fillPaint)
                val rimStroke = maxOf(borderWidthPx, 1.4f * density)
                strokePaint.color = if (borderWidthPx > 0f && colors.ballBorderColor != Color.TRANSPARENT) {
                    colors.ballBorderColor
                } else {
                    (colors.accentColor and 0x00FFFFFF) or (0x88 shl 24)
                }
                strokePaint.strokeWidth = rimStroke
                canvas.drawPath(path, strokePaint)
            }

            QuickBallBallStyle.DUOTONE_RING -> {
                val outerFill = QuickBallTheme.blendArgb(colors.surfaceColor, colors.accentColor, 0.28f)
                fillPaint.color = outerFill
                canvas.drawCircle(cx, cy, fullRadius - borderWidthPx / 2f, fillPaint)
                if (borderWidthPx > 0f) {
                    drawBorderCircle(canvas, cx, cy, fullRadius - borderWidthPx / 2f, borderWidthPx, colors.ballBorderColor)
                }
                fillPaint.color = fillColor
                canvas.drawCircle(cx, cy, fullRadius * 0.68f, fillPaint)
            }
        }
    }

    private fun drawBorderCircle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        widthPx: Float,
        color: Int,
    ) {
        if (widthPx <= 0f || radius <= 0f) return
        strokePaint.color = color
        strokePaint.strokeWidth = widthPx
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    override fun getOutline(outline: Outline) {
        val scale = if (style == QuickBallBallStyle.MINIMAL) 0.72f else 1f
        applyConvexOutline(outline, bounds, shapeKind, path, radiusScale = scale)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Renders all 8 shortcut button container styles across both system shortcuts and app shortcuts.
 */
class ShortcutBadgeDrawable(
    private val style: QuickBallShortcutStyle,
    private val colors: QuickBallColors,
    private val borderWidthPx: Float,
    private val density: Float,
    private val isAppFullBleed: Boolean,
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val rect = RectF()
    private var ambientHaloShader: RadialGradient? = null

    private val shapeKind = shapeKindForShortcutStyle(style) ?: OverlayShapeKind.CIRCLE

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        val minDim = min(bounds.width(), bounds.height()).toFloat()
        val r = minDim / 2f

        if (style == QuickBallShortcutStyle.DIAMOND_TILES && r > 0f) {
            val rimHalf = maxOf(borderWidthPx, 1.4f * density) * 0.5f
            buildRoundedPolygonPath(
                path,
                cx,
                cy,
                (r * 0.96f - rimHalf).coerceAtLeast(1f),
                sides = 4,
                startAngleDeg = -90f,
                cornerRadiusRatio = 0.22f,
            )
        }

        if (style == QuickBallShortcutStyle.FLOATING_ICON && r > 0f) {
            val isLightGlyph = QuickBallTheme.relativeLuminance(colors.accentColor or (0xFF shl 24)) > 0.18
            val haloColor = if (isLightGlyph) Color.argb(95, 0, 0, 0) else Color.argb(120, 255, 255, 255)
            ambientHaloShader =
                RadialGradient(
                    cx,
                    cy,
                    r * 0.92f,
                    intArrayOf(haloColor, Color.TRANSPARENT),
                    floatArrayOf(0.25f, 1f),
                    Shader.TileMode.CLAMP,
                )
        } else {
            ambientHaloShader = null
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val minDim = min(b.width(), b.height()).toFloat()
        if (minDim <= 0f) return
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val r = minDim / 2f

        when (style) {
            QuickBallShortcutStyle.FULL_BLEED -> {
                val inset = borderWidthPx / 2f
                if (!isAppFullBleed) {
                    fillPaint.color = colors.surfaceColor
                    canvas.drawCircle(cx, cy, r - inset, fillPaint)
                }
                if (borderWidthPx > 0f) {
                    strokePaint.color = colors.borderColor
                    strokePaint.strokeWidth = borderWidthPx
                    canvas.drawCircle(cx, cy, r - inset, strokePaint)
                }
            }

            QuickBallShortcutStyle.CONTAINER_FRAME -> {
                val frameW = maxOf(borderWidthPx, 1.6f * density)
                val inset = frameW / 2f
                fillPaint.color = colors.surfaceColor
                canvas.drawCircle(cx, cy, r - inset, fillPaint)
                strokePaint.color = if (borderWidthPx > 0f && colors.borderColor != Color.TRANSPARENT) {
                    colors.borderColor
                } else {
                    (colors.accentColor and 0x00FFFFFF) or (0x88 shl 24)
                }
                strokePaint.strokeWidth = frameW
                canvas.drawCircle(cx, cy, r - inset, strokePaint)
            }

            QuickBallShortcutStyle.MONOCHROME -> {
                val inset = borderWidthPx / 2f
                fillPaint.color = QuickBallTheme.blendArgb(colors.surfaceColor, colors.accentColor, 0.14f)
                canvas.drawCircle(cx, cy, r - inset, fillPaint)
                if (borderWidthPx > 0f) {
                    strokePaint.color = colors.borderColor
                    strokePaint.strokeWidth = borderWidthPx
                    canvas.drawCircle(cx, cy, r - inset, strokePaint)
                }
            }

            QuickBallShortcutStyle.SQUIRCLE_TILES -> {
                val strokeW = maxOf(borderWidthPx, 1.2f * density)
                val inset = strokeW / 2f
                val rr = r - inset
                rect.set(cx - rr, cy - rr, cx + rr, cy + rr)
                val corner = (rr * 2f) * 0.28f
                fillPaint.color = QuickBallTheme.blendArgb(colors.surfaceColor, colors.accentColor, 0.08f)
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
                strokePaint.color = if (borderWidthPx > 0f && colors.borderColor != Color.TRANSPARENT) {
                    colors.borderColor
                } else {
                    (colors.accentColor and 0x00FFFFFF) or (0x70 shl 24)
                }
                strokePaint.strokeWidth = strokeW
                canvas.drawRoundRect(rect, corner, corner, strokePaint)
            }

            QuickBallShortcutStyle.GLASS_RING -> {
                val ringW = maxOf(borderWidthPx, 2.0f * density)
                val rr = r - ringW / 2f
                val frostedBg = (colors.surfaceColor and 0x00FFFFFF) or (0x9C shl 24)
                fillPaint.color = frostedBg
                canvas.drawCircle(cx, cy, rr, fillPaint)
                strokePaint.color = colors.accentColor
                strokePaint.strokeWidth = ringW
                canvas.drawCircle(cx, cy, rr, strokePaint)
            }

            QuickBallShortcutStyle.SOLID_ACCENT -> {
                val inset = borderWidthPx / 2f
                fillPaint.color = colors.accentColor
                canvas.drawCircle(cx, cy, r - inset, fillPaint)
                if (borderWidthPx > 0f) {
                    strokePaint.color = QuickBallTheme.contrastingOnColor(colors.accentColor)
                    strokePaint.strokeWidth = borderWidthPx
                    canvas.drawCircle(cx, cy, r - inset, strokePaint)
                }
            }

            QuickBallShortcutStyle.FLOATING_ICON -> {
                if (ambientHaloShader != null) {
                    fillPaint.shader = ambientHaloShader
                    canvas.drawCircle(cx, cy, r * 0.92f, fillPaint)
                    fillPaint.shader = null
                }
            }

            QuickBallShortcutStyle.DIAMOND_TILES -> {
                val strokeW = maxOf(borderWidthPx, 1.4f * density)
                fillPaint.color = QuickBallTheme.blendArgb(colors.surfaceColor, colors.accentColor, 0.1f)
                canvas.drawPath(path, fillPaint)
                strokePaint.color = if (borderWidthPx > 0f && colors.borderColor != Color.TRANSPARENT) {
                    colors.borderColor
                } else {
                    (colors.accentColor and 0x00FFFFFF) or (0x88 shl 24)
                }
                strokePaint.strokeWidth = strokeW
                canvas.drawPath(path, strokePaint)
            }
        }
    }

    override fun getOutline(outline: Outline) {
        if (style == QuickBallShortcutStyle.FLOATING_ICON) {
            outline.setEmpty()
            return
        }
        applyConvexOutline(outline, bounds, shapeKind, path)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Shared layout sizing helper so FloatTouchView keeps icons proportional inside compact/angular shapes.
 */
internal fun ballIconSizePx(ballSizeDp: Float, style: QuickBallBallStyle, density: Float): Int {
    val factor =
        when (style) {
            QuickBallBallStyle.MINIMAL,
            QuickBallBallStyle.CONCENTRIC,
            QuickBallBallStyle.DIAMOND,
            QuickBallBallStyle.DUOTONE_RING -> 0.78f
            else -> 1f
        }
    return (((ballSizeDp - 16f).coerceAtLeast(18f) * factor) * density).toInt().coerceAtLeast(16)
}
