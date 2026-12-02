// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.utils.AppIconUtil
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_PREVIEW_HEIGHT_DP = 210f

@Composable
fun QuickBallMenuPreview(
    actions: List<Action>,
    connectorStyle: MenuConnectorStyle,
    connectorColor: Color,
    connectorWidthDp: Float,
    ballSizeDp: Float,
    buttonSizeDp: Float,
    menuRadiusDp: Float,
    iconSizeDp: Float,
    ballColor: Color,
    ballIconColor: Color,
    buttonColor: Color,
    buttonIconColor: Color,
    isBorderEnabled: Boolean,
    borderWidthDp: Float,
    borderColor: Color,
    ballBorderColor: Color,
    shortcutStyle: QuickBallShortcutStyle = QuickBallShortcutStyle.FULL_BLEED,
    iconPack: QuickBallIconPack = QuickBallIconPack.CLASSIC,
    ballStyle: QuickBallBallStyle = QuickBallBallStyle.CLASSIC,
    resolvedColors: QuickBallColors? = null,
    isOnRight: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (actions.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current.density
    val halfFab = ballSizeDp / 2f
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val previewColors =
        resolvedColors
            ?: remember(
                buttonColor,
                connectorColor,
                borderColor,
                buttonIconColor,
                ballColor,
                ballIconColor,
                ballBorderColor,
            ) {
                QuickBallColors(
                    surfaceColor = buttonColor.toArgb(),
                    accentColor = connectorColor.toArgb(),
                    borderColor = borderColor.toArgb(),
                    contentColor = buttonIconColor.toArgb(),
                    ballColor = ballColor.toArgb(),
                    ballIconColor = ballIconColor.toArgb(),
                    ballBorderColor = ballBorderColor.toArgb(),
                    connectorColor = connectorColor.toArgb(),
                    pillColor = connectorColor.toArgb(),
                )
            }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val layout = remember(actions.size, buttonSizeDp, menuRadiusDp, halfFab) {
            FanLayout.compute(
                count = actions.size,
                buttonSize = buttonSizeDp,
                radius = menuRadiusDp,
                halfFab = halfFab,
                density = 1f,
            )
        }

        val reach = layout.offsets.maxOf { -it.first } + buttonSizeDp / 2f
        val halfHeight = max(
            layout.offsets.maxOf { abs(it.second) } + buttonSizeDp / 2f,
            max(halfFab, layout.arcRadius),
        )
        val fullWidth = reach + halfFab
        val fullHeight = halfHeight * 2f
        val scale = min(1f, min(maxWidth.value / fullWidth, MAX_PREVIEW_HEIGHT_DP / fullHeight))
        val ballCenterX = if (isOnRight) reach else halfFab
        val effectiveBorderDp = if (isBorderEnabled) borderWidthDp * scale else 0f

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier.size((fullWidth * scale).dp, (fullHeight * scale).dp),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawSampleConnectors(
                        layout = layout,
                        style = connectorStyle,
                        color = connectorColor,
                        center = Offset((ballCenterX * scale).dp.toPx(), (halfHeight * scale).dp.toPx()),
                        unit = scale.dp.toPx(),
                        strokeWidth = (connectorWidthDp * scale).dp.toPx(),
                        halfBall = halfFab,
                        halfButton = buttonSizeDp / 2f,
                        isOnRight = isOnRight,
                    )
                }

                val effectiveSysTint =
                    when (shortcutStyle) {
                        QuickBallShortcutStyle.SOLID_ACCENT -> Color(QuickBallTheme.contrastingOnColor(previewColors.accentColor))
                        QuickBallShortcutStyle.FLOATING_ICON -> Color(previewColors.accentColor)
                        else -> buttonIconColor
                    }

                actions.forEachIndexed { index, action ->
                    key(index, action) {
                        val (rawOffsetX, offsetY) = layout.offsets[index]
                        val offsetX = if (isOnRight) rawOffsetX else -rawOffsetX
                        val appAction = action as? Action.OpenApp
                        val isApp = appAction != null && appAction.packageName.isNotBlank()
                        val isAppFullBleed =
                            isApp && (shortcutStyle == QuickBallShortcutStyle.FULL_BLEED || shortcutStyle == QuickBallShortcutStyle.SQUIRCLE_TILES)
                        val scaledDensity = density * scale.coerceAtLeast(0.25f)
                        val itemBadge = remember(shortcutStyle, previewColors, effectiveBorderDp, density, scaledDensity, isAppFullBleed) {
                            ShortcutBadgeDrawable(
                                style = shortcutStyle,
                                colors = previewColors,
                                borderWidthPx = effectiveBorderDp * density,
                                density = scaledDensity,
                                isAppFullBleed = isAppFullBleed,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .offset(
                                    x = ((ballCenterX + offsetX - buttonSizeDp / 2f) * scale).dp,
                                    y = ((halfHeight + offsetY - buttonSizeDp / 2f) * scale).dp,
                                )
                                .size((buttonSizeDp * scale).dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { composeCanvas ->
                                    itemBadge.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                                    itemBadge.draw(composeCanvas.nativeCanvas)
                                }
                            }

                            val isMonochrome = shortcutStyle == QuickBallShortcutStyle.MONOCHROME
                            var loadedAppIcon by remember(appAction?.packageName, isMonochrome) { mutableStateOf<Pair<ImageBitmap, Boolean>?>(null) }

                            LaunchedEffect(appAction?.packageName, isMonochrome) {
                                if (appAction != null && appAction.packageName.isNotBlank()) {
                                    loadedAppIcon = withContext(Dispatchers.IO) {
                                        try {
                                            val pkg = appAction.packageName
                                            if (isMonochrome) {
                                                val monoBmp = AppIconUtil.monochromeAppIcon(context, pkg)
                                                if (monoBmp != null) {
                                                    val isMonoMask = AppIconUtil.themedMode(monoBmp) == AppIconUtil.ThemedMode.MONO
                                                    monoBmp.asImageBitmap() to isMonoMask
                                                } else {
                                                    drawableToSafeBitmap(context.packageManager.getApplicationIcon(pkg)) to false
                                                }
                                            } else {
                                                drawableToSafeBitmap(context.packageManager.getApplicationIcon(pkg)) to false
                                            }
                                        } catch (_: Exception) {
                                            null
                                        }
                                    }
                                } else {
                                    loadedAppIcon = null
                                }
                            }

                            val iconEntry = if (isApp) loadedAppIcon else null
                            if (iconEntry != null) {
                                val (bmp, isMonoMask) = iconEntry
                                if (shortcutStyle == QuickBallShortcutStyle.FULL_BLEED) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding((2f * scale).dp)
                                            .clip(CircleShape),
                                    )
                                } else if (shortcutStyle == QuickBallShortcutStyle.SQUIRCLE_TILES) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding((4f * scale).dp)
                                            .clip(RoundedCornerShape((buttonSizeDp * 0.28f * scale).dp)),
                                    )
                                } else if (shortcutStyle == QuickBallShortcutStyle.MONOCHROME) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        colorFilter = if (isMonoMask) ColorFilter.tint(effectiveSysTint) else grayscaleFilter,
                                        modifier = Modifier.size((iconSizeDp * scale).dp),
                                    )
                                } else {
                                    val appScale =
                                        when (shortcutStyle) {
                                            QuickBallShortcutStyle.FLOATING_ICON -> 1.15f
                                            QuickBallShortcutStyle.DIAMOND_TILES -> 0.88f
                                            else -> 1f
                                        }
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier.size((iconSizeDp * appScale * scale).dp),
                                    )
                                }
                            } else {
                                val iconRes = QuickBallIconResolver.resolveIcon(action, iconPack)
                                val sysScale =
                                    when (shortcutStyle) {
                                        QuickBallShortcutStyle.FLOATING_ICON -> 1.15f
                                        QuickBallShortcutStyle.DIAMOND_TILES -> 0.88f
                                        else -> 1f
                                    }
                                Icon(
                                    painter = painterResource(id = iconRes),
                                    contentDescription = null,
                                    tint = effectiveSysTint,
                                    modifier = Modifier.size((iconSizeDp * sysScale * scale).dp),
                                )
                            }
                        }
                    }
                }

                val centerIconRatio = ((ballSizeDp - 16f).coerceAtLeast(18f)) / ballSizeDp.coerceAtLeast(1f)
                BallStyleBadge(
                    style = ballStyle,
                    colors = previewColors,
                    borderWidthDp = effectiveBorderDp,
                    iconRes = R.drawable.ic_menu_close,
                    iconFraction = centerIconRatio,
                    scale = scale,
                    modifier = Modifier
                        .offset(
                            x = ((ballCenterX - halfFab) * scale).dp,
                            y = ((halfHeight - halfFab) * scale).dp,
                        )
                        .size((ballSizeDp * scale).dp),
                )
            }
        }
    }
}

private fun drawableToSafeBitmap(d: Drawable): ImageBitmap {
    val w = if (d.intrinsicWidth > 0) d.intrinsicWidth.coerceAtMost(256) else 128
    val h = if (d.intrinsicHeight > 0) d.intrinsicHeight.coerceAtMost(256) else 128
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    d.setBounds(0, 0, c.width, c.height)
    d.draw(c)
    return bmp.asImageBitmap()
}
