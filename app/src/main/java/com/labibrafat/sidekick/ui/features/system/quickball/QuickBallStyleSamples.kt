// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val SAMPLE_ITEM_COUNT = 3
private const val SAMPLE_BALL_SIZE = 42f
private const val SAMPLE_BUTTON_SIZE = 44f
private const val SAMPLE_RADIUS = 84f
private const val SAMPLE_ICON_FRACTION = 0.32f
private val DefaultSampleStrokeWidth = 1.6.dp

private val SampleLayout = FanLayout.compute(
    count = SAMPLE_ITEM_COUNT,
    buttonSize = SAMPLE_BUTTON_SIZE,
    radius = SAMPLE_RADIUS,
    halfFab = SAMPLE_BALL_SIZE / 2f,
    density = 1f,
)

fun DrawScope.drawSampleConnectors(
    layout: FanLayout,
    style: MenuConnectorStyle,
    color: Color,
    center: Offset,
    unit: Float,
    strokeWidth: Float,
    halfBall: Float,
    halfButton: Float,
    isOnRight: Boolean = true,
) {
    if (style == MenuConnectorStyle.NONE) return

    val renderer = ConnectorRenderer(style, color.toArgb(), strokeWidth)
    val isArc = style == MenuConnectorStyle.ARC
    val isOrbit = style == MenuConnectorStyle.ORBIT_RINGS
    val baseStart = if (isArc) layout.arcRadius * unit else (halfBall + ConnectorRenderer.INSET_DP) * unit
    val activeOffsets = if (isOnRight) layout.offsets else layout.offsets.map { (-it.first) to it.second }
    val (ringStart, ringSweep) = FanLayout.angleRange(activeOffsets)

    val orbitRadii = if (isOrbit) FanLayout.orbitRadii(activeOffsets, unit, baseStart, halfButton, unit) else null
    val orbitOuter = orbitRadii?.second ?: baseStart

    drawIntoCanvas { composeCanvas ->
        val canvas = composeCanvas.nativeCanvas

        if (isArc && layout.arcEdgeAngle > 0f && activeOffsets.size >= 2) {
            val arcStartDeg = if (isOnRight) 180.0 - layout.arcEdgeAngle else -layout.arcEdgeAngle.toDouble()
            renderer.drawRing(
                canvas,
                center.x,
                center.y,
                baseStart,
                Math.toRadians(arcStartDeg),
                Math.toRadians(2.0 * layout.arcEdgeAngle),
                opacity = 1f,
            )
        } else if (renderer.hasRing && activeOffsets.isNotEmpty()) {
            renderer.drawRing(canvas, center.x, center.y, baseStart, ringStart, ringSweep, opacity = 1f)
        } else if (orbitRadii != null) {
            renderer.drawOrbitRings(canvas, center.x, center.y, orbitRadii.first, orbitRadii.second, ringStart, ringSweep, opacity = 1f)
        }

        val bends = FanLayout.curveBends(activeOffsets)
        val spokeStart = if (orbitRadii != null) orbitOuter else baseStart

        activeOffsets.forEachIndexed { index, (offsetX, offsetY) ->
            val distance = hypot(offsetX, offsetY)
            if (distance <= 0f) return@forEachIndexed
            val spokeEnd = (distance - halfButton) * unit
            if (spokeEnd <= spokeStart) return@forEachIndexed

            renderer.drawConnector(
                canvas = canvas,
                centerX = center.x,
                centerY = center.y,
                directionX = offsetX / distance,
                directionY = offsetY / distance,
                start = spokeStart,
                end = spokeEnd,
                opacity = 1f,
                bend = bends.getOrElse(index) { 0f },
            )
        }

        if (style == MenuConnectorStyle.WEB_CONSTELLATION && activeOffsets.size >= 2) {
            val trim = halfButton * unit
            for (i in 0 until activeOffsets.size - 1) {
                val (ox1, oy1) = activeOffsets[i]
                val (ox2, oy2) = activeOffsets[i + 1]
                renderer.drawTrimmedConstellationEdge(
                    canvas = canvas,
                    cx1 = center.x + ox1 * unit,
                    cy1 = center.y + oy1 * unit,
                    cx2 = center.x + ox2 * unit,
                    cy2 = center.y + oy2 * unit,
                    trim1 = trim,
                    trim2 = trim,
                    opacity = 1f,
                )
            }
        }
    }
}

@Composable
fun ConnectorStyleSample(
    style: MenuConnectorStyle,
    connectorColor: Color,
    itemColor: Color,
    ballColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = DefaultSampleStrokeWidth,
    itemBorderColor: Color? = null,
    ballBorderColor: Color? = null,
    itemIconColor: Color? = null,
    ballIconColor: Color? = null,
) {
    Canvas(modifier = modifier) {
        val halfBall = SAMPLE_BALL_SIZE / 2f
        val halfButton = SAMPLE_BUTTON_SIZE / 2f

        val reach = SampleLayout.offsets.maxOf { -it.first } + halfButton
        val halfHeight = max(SampleLayout.offsets.maxOf { abs(it.second) } + halfButton, halfBall)
        val fullWidth = reach + halfBall
        val unit = min(size.width / fullWidth, size.height / (halfHeight * 2f))

        val center = Offset(
            x = (size.width - fullWidth * unit) / 2f + reach * unit,
            y = size.height / 2f,
        )

        drawSampleConnectors(
            layout = SampleLayout,
            style = style,
            color = connectorColor,
            center = center,
            unit = unit,
            strokeWidth = strokeWidth.toPx(),
            halfBall = halfBall,
            halfButton = halfButton,
        )

        val borderStroke = Stroke(width = strokeWidth.toPx())
        val iconRadius = halfButton * unit * SAMPLE_ICON_FRACTION

        SampleLayout.offsets.forEach { (offsetX, offsetY) ->
            val itemCenter = center + Offset(offsetX * unit, offsetY * unit)
            drawCircle(color = itemColor, radius = halfButton * unit, center = itemCenter)
            itemBorderColor?.let {
                drawCircle(it, radius = halfButton * unit - borderStroke.width / 2f, center = itemCenter, style = borderStroke)
            }
            itemIconColor?.let { drawCircle(it, radius = iconRadius, center = itemCenter) }
        }

        drawCircle(color = ballColor, radius = halfBall * unit, center = center)
        ballBorderColor?.let {
            drawCircle(it, radius = halfBall * unit - borderStroke.width / 2f, center = center, style = borderStroke)
        }
        ballIconColor?.let { drawCircle(it, radius = iconRadius, center = center) }
    }
}

@Composable
fun BallStyleBadge(
    style: QuickBallBallStyle,
    colors: QuickBallColors,
    borderWidthDp: Float,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_menu_open,
    iconFraction: Float = 0.44f,
    scale: Float = 1f,
) {
    val rawDensity = LocalDensity.current.density
    val density = rawDensity * scale.coerceAtLeast(0.25f)
    val drawable = remember(style, colors, borderWidthDp, rawDensity, density) {
        BallBadgeDrawable(
            style = style,
            colors = colors,
            borderWidthPx = borderWidthDp * rawDensity,
            density = density,
        )
    }
    val iconColor = Color(QuickBallTheme.resolveBallIconColor(colors, style))
    val effectiveFraction =
        when (style) {
            QuickBallBallStyle.MINIMAL,
            QuickBallBallStyle.CONCENTRIC,
            QuickBallBallStyle.DIAMOND,
            QuickBallBallStyle.DUOTONE_RING -> iconFraction * 0.78f
            else -> iconFraction
        }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { composeCanvas ->
                drawable.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                drawable.draw(composeCanvas.nativeCanvas)
            }
        }
        val iconSize = min(maxWidth.value, maxHeight.value) * effectiveFraction
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(iconSize.dp),
        )
    }
}

@Composable
fun ShortcutStyleBadge(
    style: QuickBallShortcutStyle,
    colors: QuickBallColors,
    borderWidthDp: Float,
    modifier: Modifier = Modifier,
    isSampleAppTile: Boolean = false,
    iconRes: Int = R.drawable.rounded_home_24,
) {
    val density = LocalDensity.current.density
    val isFullBleedApp =
        isSampleAppTile && (style == QuickBallShortcutStyle.FULL_BLEED || style == QuickBallShortcutStyle.SQUIRCLE_TILES)
    val drawable = remember(style, colors, borderWidthDp, density, isFullBleedApp) {
        ShortcutBadgeDrawable(
            style = style,
            colors = colors,
            borderWidthPx = borderWidthDp * density,
            density = density,
            isAppFullBleed = isFullBleedApp,
        )
    }

    val glyphTint =
        when (style) {
            QuickBallShortcutStyle.SOLID_ACCENT -> Color(QuickBallTheme.contrastingOnColor(colors.accentColor))
            QuickBallShortcutStyle.FLOATING_ICON -> Color(colors.accentColor)
            else -> Color(colors.contentColor)
        }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { composeCanvas ->
                drawable.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                drawable.draw(composeCanvas.nativeCanvas)
            }
        }
        val badgeSize = min(maxWidth.value, maxHeight.value)
        if (isSampleAppTile) {
            val tileShape =
                when (style) {
                    QuickBallShortcutStyle.SQUIRCLE_TILES -> RoundedCornerShape((badgeSize * 0.28f).dp)
                    else -> CircleShape
                }
            val tileSize =
                when (style) {
                    QuickBallShortcutStyle.FULL_BLEED -> badgeSize
                    QuickBallShortcutStyle.SQUIRCLE_TILES -> badgeSize * 0.84f
                    QuickBallShortcutStyle.DIAMOND_TILES -> badgeSize * 0.46f
                    QuickBallShortcutStyle.FLOATING_ICON -> badgeSize * 0.68f
                    else -> badgeSize * 0.56f
                }
            val tileBrush =
                if (style == QuickBallShortcutStyle.MONOCHROME) {
                    Brush.linearGradient(listOf(glyphTint, glyphTint))
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(colors.accentColor),
                            Color(QuickBallTheme.blendArgb(colors.accentColor, AndroidColor.WHITE, 0.35f)),
                        ),
                    )
                }
            Box(
                modifier = Modifier
                    .size(tileSize.dp)
                    .clip(tileShape)
                    .background(tileBrush),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_apps_24),
                    contentDescription = null,
                    tint = Color(QuickBallTheme.contrastingOnColor(colors.accentColor)),
                    modifier = Modifier.size((tileSize * 0.62f).dp),
                )
            }
        } else {
            val iconScale =
                when (style) {
                    QuickBallShortcutStyle.FLOATING_ICON -> 0.56f
                    QuickBallShortcutStyle.DIAMOND_TILES -> 0.44f
                    else -> 0.5f
                }
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = glyphTint,
                modifier = Modifier.size((badgeSize * iconScale).dp),
            )
        }
    }
}

@Composable
fun EdgePillSampleCanvas(
    style: QuickBallPillStyle,
    colors: QuickBallColors,
    pillAlpha: Float,
    modifier: Modifier = Modifier,
    thicknessDp: Float = 3.5f,
    edgeOffsetDp: Float = 0f,
    borderWidthDp: Float = 0f,
    isOnRight: Boolean = true,
) {
    val density = LocalDensity.current.density
    val renderer = remember { EdgePillRenderer() }
    Canvas(modifier = modifier) {
        drawIntoCanvas { composeCanvas ->
            renderer.draw(
                canvas = composeCanvas.nativeCanvas,
                width = size.width,
                height = size.height,
                density = density,
                style = style,
                onRight = isOnRight,
                colors = colors,
                alphaFraction = pillAlpha,
                strokeWidthPx = (thicknessDp * density).coerceAtLeast(1f),
                edgeOffsetPx = edgeOffsetDp * density,
                borderWidthPx = borderWidthDp * density,
            )
        }
    }
}
