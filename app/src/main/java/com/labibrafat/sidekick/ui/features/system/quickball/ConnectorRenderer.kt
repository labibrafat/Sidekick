// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class ConnectorRenderer(
    val style: MenuConnectorStyle,
    private val color: Int,
    private val strokeWidth: Float,
) {
    companion object {
        const val INSET_DP = 8f
        private const val DOT_SIZE_RATIO = 1.85f
        private const val DOT_SPACING_RATIO = 4.6f
        private const val DASH_LENGTH_RATIO = 3.2f
        private const val DASH_GAP_RATIO = 3.8f
        private const val CURVE_BEND = 0.25f
        private const val TAPER_START_RATIO = 4.4f
        private const val TAPER_END_RATIO = 0.35f
        private const val WAVE_AMPLITUDE_RATIO = 2.0f
        private const val WAVE_LENGTH_RATIO = 12.0f
        private const val WAVE_SEGMENTS_PER_HALF = 8
        private const val ZIGZAG_AMPLITUDE_RATIO = 1.9f
        private const val ZIGZAG_LENGTH_RATIO = 6.2f
        private const val DOUBLE_RAIL_RATIO = 0.62f
        private const val DOUBLE_OFFSET_RATIO = 1.85f
        private val GLOW_LAYERS = listOf(9.0f to 0.14f, 5.4f to 0.26f, 2.8f to 0.44f)
        private const val FADE_END_ALPHA = 0.02f
        private const val BUBBLE_START_RATIO = 0.5f
        private const val BUBBLE_END_RATIO = 1.75f
        private const val CHEVRON_SPACING_RATIO = 4.6f
        private const val CHEVRON_ARM_RATIO = 2.3f
        private const val SIGNAL_TICK_SPACING_RATIO = 4.4f
        private const val SIGNAL_TICK_HALF_RATIO = 1.55f
    }

    val hasRing = style == MenuConnectorStyle.LINE_RING || style == MenuConnectorStyle.DOT_RING
    private val isDotted = style == MenuConnectorStyle.DOTTED || style == MenuConnectorStyle.DOT_RING
    private val baseAlpha = Color.alpha(color)
    private val opaqueColor = color or 0xFF000000.toInt()
    private val glowCoreColor = QuickBallTheme.blendArgb(opaqueColor, Color.WHITE, 0.55f)
    private val fadeEndColor = (color and 0x00FFFFFF) or ((FADE_END_ALPHA * 255).toInt() shl 24)
    private val dotRadius = strokeWidth * DOT_SIZE_RATIO / 2f
    private val dotSpacing = strokeWidth * DOT_SPACING_RATIO

    private val path = Path()
    private val bounds = RectF()
    private val line = Line()
    private var pointBuffer = FloatArray(64)
    private var lastFadeShader: LinearGradient? = null
    private var lastFadeSx = Float.NaN
    private var lastFadeSy = Float.NaN
    private var lastFadeEx = Float.NaN
    private var lastFadeEy = Float.NaN
    private val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.strokeWidth = this@ConnectorRenderer.strokeWidth
            this.strokeCap = Paint.Cap.ROUND
            this.strokeJoin = Paint.Join.ROUND
        }

    fun drawRing(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        startAngle: Double,
        sweepAngle: Double,
        opacity: Float,
    ) {
        if (opacity <= 0f || radius <= 0f) return
        setOpacity(opacity)

        if (isDotted) {
            paint.style = Paint.Style.FILL
            if (sweepAngle <= 1e-4) {
                canvas.drawCircle(
                    centerX + (cos(startAngle) * radius).toFloat(),
                    centerY + (sin(startAngle) * radius).toFloat(),
                    dotRadius,
                    paint,
                )
                return
            }
            val steps = max(1, (radius * sweepAngle / dotSpacing).roundToInt())
            for (step in 0..steps) {
                val angle = startAngle + sweepAngle * step / steps
                canvas.drawCircle(
                    centerX + (cos(angle) * radius).toFloat(),
                    centerY + (sin(angle) * radius).toFloat(),
                    dotRadius,
                    paint,
                )
            }
            return
        }

        if (sweepAngle <= 1e-4) return
        paint.style = Paint.Style.STROKE
        bounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        canvas.drawArc(
            bounds,
            Math.toDegrees(startAngle).toFloat(),
            Math.toDegrees(sweepAngle).toFloat(),
            false,
            paint,
        )
    }

    /**
     * Draws two concentric orbital tracks with orbital beads for [MenuConnectorStyle.ORBIT_RINGS].
     */
    fun drawOrbitRings(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        innerRadius: Float,
        outerRadius: Float,
        startAngleRad: Double,
        sweepAngleRad: Double,
        opacity: Float,
    ) {
        if (opacity <= 0f || outerRadius <= 0f) return
        setOpacity(opacity)

        val startDeg = Math.toDegrees(startAngleRad).toFloat()
        val sweepDeg = Math.toDegrees(sweepAngleRad).toFloat()

        if (sweepAngleRad <= 1e-4) {
            paint.style = Paint.Style.FILL
            if (innerRadius > 0f) {
                canvas.drawCircle(
                    centerX + (cos(startAngleRad) * innerRadius).toFloat(),
                    centerY + (sin(startAngleRad) * innerRadius).toFloat(),
                    strokeWidth * 1.15f,
                    paint,
                )
            }
            canvas.drawCircle(
                centerX + (cos(startAngleRad) * outerRadius).toFloat(),
                centerY + (sin(startAngleRad) * outerRadius).toFloat(),
                strokeWidth * 1.0f,
                paint,
            )
            paint.strokeWidth = strokeWidth
            return
        }

        if (innerRadius > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = strokeWidth * 0.72f
            bounds.set(centerX - innerRadius, centerY - innerRadius, centerX + innerRadius, centerY + innerRadius)
            canvas.drawArc(bounds, startDeg, sweepDeg, false, paint)

            // Midpoint orbital node on inner track
            val midAngle = startAngleRad + sweepAngleRad * 0.5
            paint.style = Paint.Style.FILL
            canvas.drawCircle(
                centerX + (cos(midAngle) * innerRadius).toFloat(),
                centerY + (sin(midAngle) * innerRadius).toFloat(),
                strokeWidth * 1.15f,
                paint,
            )
        }

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth * 1.05f
        bounds.set(centerX - outerRadius, centerY - outerRadius, centerX + outerRadius, centerY + outerRadius)
        canvas.drawArc(bounds, startDeg, sweepDeg, false, paint)

        // End beads on outer track
        paint.style = Paint.Style.FILL
        val endAngles = doubleArrayOf(startAngleRad, startAngleRad + sweepAngleRad)
        for (a in endAngles) {
            canvas.drawCircle(
                centerX + (cos(a) * outerRadius).toFloat(),
                centerY + (sin(a) * outerRadius).toFloat(),
                strokeWidth * 1.0f,
                paint,
            )
        }
        paint.strokeWidth = strokeWidth
    }

    fun drawConstellationEdge(
        canvas: Canvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        opacity: Float,
    ) {
        if (opacity <= 0f) return
        setOpacity(opacity * 0.72f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth * 0.75f
        canvas.drawLine(x1, y1, x2, y2, paint)
        paint.strokeWidth = strokeWidth
    }

    fun drawTrimmedConstellationEdge(
        canvas: Canvas,
        cx1: Float,
        cy1: Float,
        cx2: Float,
        cy2: Float,
        trim1: Float,
        trim2: Float,
        opacity: Float,
    ) {
        val dx = cx2 - cx1
        val dy = cy2 - cy1
        val dist = hypot(dx, dy)
        if (dist <= trim1 + trim2 + 2f) return
        val ux = dx / dist
        val uy = dy / dist
        drawConstellationEdge(
            canvas = canvas,
            x1 = cx1 + ux * trim1,
            y1 = cy1 + uy * trim1,
            x2 = cx2 - ux * trim2,
            y2 = cy2 - uy * trim2,
            opacity = opacity,
        )
    }

    fun drawConnector(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        directionX: Float,
        directionY: Float,
        start: Float,
        end: Float,
        opacity: Float,
        bend: Float = 0f,
    ) {
        if (end <= start || opacity <= 0f) return
        setOpacity(opacity)

        line.set(centerX, centerY, directionX, directionY, start, end)

        when (style) {
            MenuConnectorStyle.NONE -> Unit
            MenuConnectorStyle.DOTTED,
            MenuConnectorStyle.DOT_RING,
            -> drawDots(canvas, line)
            MenuConnectorStyle.DASH -> drawDashes(canvas, line)
            MenuConnectorStyle.FADE -> drawFade(canvas, line)
            MenuConnectorStyle.CURVE -> drawCurve(canvas, line, bend)
            MenuConnectorStyle.TAPER -> drawTaper(canvas, line)
            MenuConnectorStyle.WAVE -> {
                val floatCount = fillWavePoints(line)
                drawPolyline(canvas, pointBuffer, floatCount, Paint.Join.ROUND)
            }
            MenuConnectorStyle.ZIGZAG -> {
                val floatCount = fillZigzagPoints(line)
                drawPolyline(canvas, pointBuffer, floatCount, Paint.Join.MITER)
            }
            MenuConnectorStyle.DOUBLE -> drawDouble(canvas, line)
            MenuConnectorStyle.GLOW -> drawGlow(canvas, line)
            MenuConnectorStyle.BUBBLE -> drawBubbles(canvas, line)
            MenuConnectorStyle.CHEVRON_FLOW -> drawChevrons(canvas, line)
            MenuConnectorStyle.CIRCUIT_TRACE -> drawCircuitTrace(canvas, line, bend)
            MenuConnectorStyle.SIGNAL_TRACK -> drawSignalTrack(canvas, line)
            MenuConnectorStyle.LINE,
            MenuConnectorStyle.LINE_RING,
            MenuConnectorStyle.ARC,
            MenuConnectorStyle.WEB_CONSTELLATION,
            MenuConnectorStyle.ORBIT_RINGS,
            -> drawStraight(canvas, line)
        }
    }

    private fun setOpacity(opacity: Float) {
        paint.color = color
        paint.alpha = (baseAlpha * opacity.coerceIn(0f, 1f)).toInt()
    }

    private fun drawStraight(
        canvas: Canvas,
        line: Line,
    ) {
        paint.style = Paint.Style.STROKE
        canvas.drawLine(line.startX, line.startY, line.endX, line.endY, paint)
    }

    private fun drawDots(
        canvas: Canvas,
        line: Line,
    ) {
        paint.style = Paint.Style.FILL
        var position = if (hasRing) line.start + dotSpacing else line.start
        while (position <= line.end - dotRadius) {
            canvas.drawCircle(line.x(position), line.y(position), dotRadius, paint)
            position += dotSpacing
        }
    }

    private fun drawDashes(
        canvas: Canvas,
        line: Line,
    ) {
        paint.style = Paint.Style.STROKE
        val dashLength = strokeWidth * DASH_LENGTH_RATIO
        val dashGap = strokeWidth * DASH_GAP_RATIO

        val lastEnd = line.end - strokeWidth / 2f
        var position = line.start
        while (position < lastEnd) {
            val dashEnd = min(position + dashLength, lastEnd)
            if (dashEnd - position < strokeWidth) break
            canvas.drawLine(line.x(position), line.y(position), line.x(dashEnd), line.y(dashEnd), paint)
            position += dashLength + dashGap
        }
    }

    private fun drawFade(
        canvas: Canvas,
        line: Line,
    ) {
        val sx = line.startX
        val sy = line.startY
        val ex = line.endX
        val ey = line.endY
        if (lastFadeShader == null ||
            lastFadeSx != sx ||
            lastFadeSy != sy ||
            lastFadeEx != ex ||
            lastFadeEy != ey
        ) {
            lastFadeSx = sx
            lastFadeSy = sy
            lastFadeEx = ex
            lastFadeEy = ey
            lastFadeShader = LinearGradient(sx, sy, ex, ey, opaqueColor, fadeEndColor, Shader.TileMode.CLAMP)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth * 1.15f
        paint.shader = lastFadeShader
        canvas.drawLine(sx, sy, ex, ey, paint)
        paint.shader = null
        paint.strokeWidth = strokeWidth
    }

    private fun drawCurve(
        canvas: Canvas,
        line: Line,
        bend: Float,
    ) {
        val offset = (line.end - line.start) * CURVE_BEND * bend
        val middle = (line.start + line.end) / 2f

        paint.style = Paint.Style.STROKE
        path.reset()
        path.moveTo(line.startX, line.startY)
        path.quadTo(line.x(middle, offset), line.y(middle, offset), line.endX, line.endY)
        canvas.drawPath(path, paint)
    }

    private fun drawTaper(
        canvas: Canvas,
        line: Line,
    ) {
        val startHalf = strokeWidth * TAPER_START_RATIO / 2f
        val endHalf = strokeWidth * TAPER_END_RATIO / 2f

        paint.style = Paint.Style.FILL
        path.reset()
        path.moveTo(line.x(line.start, startHalf), line.y(line.start, startHalf))
        path.lineTo(line.x(line.end, endHalf), line.y(line.end, endHalf))
        path.lineTo(line.x(line.end, -endHalf), line.y(line.end, -endHalf))
        path.lineTo(line.x(line.start, -startHalf), line.y(line.start, -startHalf))
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawPolyline(
        canvas: Canvas,
        points: FloatArray,
        floatCount: Int,
        join: Paint.Join,
    ) {
        if (floatCount < 4) return
        paint.style = Paint.Style.STROKE
        paint.strokeJoin = join
        path.reset()
        path.moveTo(points[0], points[1])
        var i = 2
        while (i < floatCount) {
            path.lineTo(points[i], points[i + 1])
            i += 2
        }
        canvas.drawPath(path, paint)
        paint.strokeJoin = Paint.Join.ROUND
    }

    private fun drawDouble(
        canvas: Canvas,
        line: Line,
    ) {
        val offset = strokeWidth * DOUBLE_OFFSET_RATIO

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth * DOUBLE_RAIL_RATIO
        canvas.drawLine(
            line.x(line.start, -offset),
            line.y(line.start, -offset),
            line.x(line.end, -offset),
            line.y(line.end, -offset),
            paint,
        )
        canvas.drawLine(
            line.x(line.start, offset),
            line.y(line.start, offset),
            line.x(line.end, offset),
            line.y(line.end, offset),
            paint,
        )
        paint.strokeWidth = strokeWidth
    }

    private fun drawGlow(
        canvas: Canvas,
        line: Line,
    ) {
        val lineAlpha = paint.alpha
        paint.style = Paint.Style.STROKE
        val maxHaloWidth = strokeWidth * 2.5f + 36f
        for (i in GLOW_LAYERS.indices) {
            val (widthRatio, opacity) = GLOW_LAYERS[i]
            paint.strokeWidth = min(strokeWidth * widthRatio, maxHaloWidth)
            paint.alpha = (lineAlpha * opacity).toInt()
            canvas.drawLine(line.startX, line.startY, line.endX, line.endY, paint)
        }
        paint.color = glowCoreColor
        paint.strokeWidth = strokeWidth * 0.8f
        paint.alpha = lineAlpha
        canvas.drawLine(line.startX, line.startY, line.endX, line.endY, paint)
        paint.color = color
        paint.strokeWidth = strokeWidth
        paint.alpha = lineAlpha
    }

    private fun drawBubbles(
        canvas: Canvas,
        line: Line,
    ) {
        paint.style = Paint.Style.FILL
        var position = line.start
        while (position < line.end) {
            val fraction = (position - line.start) / (line.end - line.start)
            val scale = BUBBLE_START_RATIO + (BUBBLE_END_RATIO - BUBBLE_START_RATIO) * fraction
            if (position + dotRadius * scale > line.end) break
            canvas.drawCircle(line.x(position), line.y(position), dotRadius * scale, paint)
            position += dotSpacing * (0.6f + scale * 0.5f)
        }
    }

    private fun drawChevrons(
        canvas: Canvas,
        line: Line,
    ) {
        val arm = strokeWidth * CHEVRON_ARM_RATIO
        val spacing = strokeWidth * CHEVRON_SPACING_RATIO
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth * 0.9f
        var pos = line.start + arm * 1.1f
        while (pos <= line.end - arm * 0.6f) {
            path.reset()
            path.moveTo(line.x(pos - arm * 0.7f, -arm), line.y(pos - arm * 0.7f, -arm))
            path.lineTo(line.x(pos + arm * 0.5f, 0f), line.y(pos + arm * 0.5f, 0f))
            path.lineTo(line.x(pos - arm * 0.7f, arm), line.y(pos - arm * 0.7f, arm))
            canvas.drawPath(path, paint)
            pos += spacing
        }
        paint.strokeWidth = strokeWidth
    }

    private fun drawCircuitTrace(
        canvas: Canvas,
        line: Line,
        bend: Float,
    ) {
        val nodeR = min(strokeWidth * 1.15f, (line.end - line.start) * 0.28f)
        val traceEnd = max(line.start, line.end - nodeR * 1.4f)
        val usableLen = traceEnd - line.start

        paint.style = Paint.Style.STROKE
        if (usableLen <= strokeWidth * 2.5f) {
            canvas.drawLine(line.startX, line.startY, line.x(traceEnd, 0f), line.y(traceEnd, 0f), paint)
        } else {
            val sign = if (bend < 0f) -1f else 1f
            val across = strokeWidth * 2.2f * sign
            val diagAlong = min(kotlin.math.abs(across), usableLen * 0.16f)
            val p1 = line.start + usableLen * 0.28f
            val corner1 = (p1 + diagAlong).coerceAtMost(traceEnd)
            val p2 = max(corner1, line.start + usableLen * 0.72f)
            val maxLeg2 = max(corner1, traceEnd - diagAlong)
            val leg2 = min(p2, maxLeg2)

            paint.strokeJoin = Paint.Join.MITER
            path.reset()
            path.moveTo(line.startX, line.startY)
            path.lineTo(line.x(p1, 0f), line.y(p1, 0f))
            path.lineTo(line.x(corner1, across), line.y(corner1, across))
            if (leg2 > corner1 && corner1 + diagAlong < traceEnd) {
                path.lineTo(line.x(leg2, across), line.y(leg2, across))
                val returnX = min(traceEnd, leg2 + diagAlong)
                path.lineTo(line.x(returnX, 0f), line.y(returnX, 0f))
            }
            path.lineTo(line.x(traceEnd, 0f), line.y(traceEnd, 0f))
            canvas.drawPath(path, paint)
            paint.strokeJoin = Paint.Join.ROUND
        }

        paint.style = Paint.Style.FILL
        canvas.drawCircle(line.x(traceEnd, 0f), line.y(traceEnd, 0f), nodeR, paint)
    }

    private fun drawSignalTrack(
        canvas: Canvas,
        line: Line,
    ) {
        val span = line.end - line.start
        val nodeR = min(strokeWidth * 1.1f, span * 0.22f)
        val s = line.start + nodeR
        val e = max(s, line.end - nodeR)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokeWidth * 0.85f
        canvas.drawLine(line.x(s), line.y(s), line.x(e), line.y(e), paint)

        val tickSpacing = strokeWidth * SIGNAL_TICK_SPACING_RATIO
        val tickHalf = strokeWidth * SIGNAL_TICK_HALF_RATIO
        val margin = max(nodeR * 1.4f, tickSpacing * 0.4f)
        var pos = s + max(nodeR * 1.4f, tickSpacing * 0.65f)
        while (pos <= e - margin) {
            canvas.drawLine(line.x(pos, -tickHalf), line.y(pos, -tickHalf), line.x(pos, tickHalf), line.y(pos, tickHalf), paint)
            pos += tickSpacing
        }

        paint.style = Paint.Style.FILL
        if (e - s > nodeR * 2.2f) {
            canvas.drawCircle(line.x(s), line.y(s), nodeR, paint)
            canvas.drawCircle(line.x(e), line.y(e), nodeR, paint)
        } else {
            val mid = (s + e) / 2f
            canvas.drawCircle(line.x(mid), line.y(mid), nodeR, paint)
        }
        paint.strokeWidth = strokeWidth
    }

    private fun ensurePointCapacity(requiredFloats: Int): FloatArray {
        if (pointBuffer.size < requiredFloats) {
            pointBuffer = FloatArray(requiredFloats)
        }
        return pointBuffer
    }

    private fun fillWavePoints(line: Line): Int {
        val length = line.end - line.start
        val halfWave = strokeWidth * WAVE_LENGTH_RATIO / 2f
        val halves = max(1, (length / halfWave).roundToInt())
        val amplitude = strokeWidth * WAVE_AMPLITUDE_RATIO
        val steps = halves * WAVE_SEGMENTS_PER_HALF
        val needed = (steps + 1) * 2
        val buf = ensurePointCapacity(needed)

        for (p in 0..steps) {
            val fraction = p.toFloat() / steps
            val along = line.start + length * fraction
            val across = sin(fraction * halves * PI).toFloat() * amplitude
            buf[p * 2] = line.x(along, across)
            buf[p * 2 + 1] = line.y(along, across)
        }
        return needed
    }

    private fun fillZigzagPoints(line: Line): Int {
        val length = line.end - line.start
        val halfWave = strokeWidth * ZIGZAG_LENGTH_RATIO / 2f
        val halves = max(1, (length / halfWave).roundToInt())
        val amplitude = strokeWidth * ZIGZAG_AMPLITUDE_RATIO

        val pointCount = halves + 2
        val needed = pointCount * 2
        val buf = ensurePointCapacity(needed)

        for (point in 0 until pointCount) {
            val fraction: Float
            val across: Float
            when (point) {
                0 -> {
                    fraction = 0f
                    across = 0f
                }
                pointCount - 1 -> {
                    fraction = 1f
                    across = 0f
                }
                else -> {
                    val peak = point - 1
                    fraction = (peak + 0.5f) / halves
                    across = if (peak % 2 == 0) amplitude else -amplitude
                }
            }
            val along = line.start + length * fraction
            buf[point * 2] = line.x(along, across)
            buf[point * 2 + 1] = line.y(along, across)
        }
        return needed
    }

    private class Line {
        var centerX: Float = 0f
        var centerY: Float = 0f
        var directionX: Float = 0f
        var directionY: Float = 0f
        var start: Float = 0f
        var end: Float = 0f

        fun set(
            centerX: Float,
            centerY: Float,
            directionX: Float,
            directionY: Float,
            start: Float,
            end: Float,
        ) {
            this.centerX = centerX
            this.centerY = centerY
            this.directionX = directionX
            this.directionY = directionY
            this.start = start
            this.end = end
        }

        val startX get() = x(start)
        val startY get() = y(start)
        val endX get() = x(end)
        val endY get() = y(end)

        fun x(
            along: Float,
            across: Float = 0f,
        ) = centerX + directionX * along - directionY * across

        fun y(
            along: Float,
            across: Float = 0f,
        ) = centerY + directionY * along + directionX * across
    }
}
