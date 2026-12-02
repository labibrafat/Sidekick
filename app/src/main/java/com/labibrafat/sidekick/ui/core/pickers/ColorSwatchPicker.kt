// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.core.pickers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallTheme
import com.labibrafat.sidekick.utils.HapticUtil
import kotlin.math.roundToInt

private const val COMMIT_THROTTLE_MS = 80L

val DUO_PRESET_COLORS =
    listOf(
        "#00E5FF", // Electric Cyan
        "#2979FF", // Vivid Blue
        "#3F51B5", // Indigo
        "#7C4DFF", // Deep Violet
        "#9C27B0", // Purple
        "#E91E63", // Pink
        "#FF1744", // Crimson Red
        "#FF5722", // Deep Orange
        "#FF9800", // Orange
        "#FFD600", // Bright Gold
        "#00E676", // Spring Green
        "#00BFA5", // Teal
        "#FFFFFF", // Pure White
        "#B0BEC5", // Cool Silver
        "#263238", // Slate Charcoal
    )

val PILL_PRESET_COLORS =
    listOf(
        "#FFFFFF", // Crisp White
        "#121318", // Deep Obsidian
        "#00E5FF", // Electric Cyan
        "#00E676", // Neon Green
        "#FFD600", // High-Vis Yellow
        "#FF9100", // Amber Glow
        "#FF1744", // Vivid Ruby
        "#FF4081", // Hot Magenta
        "#7C4DFF", // Electric Violet
        "#2979FF", // Signal Blue
        "#ECEFF1", // Soft Frost
        "#263238", // Smoked Graphite
    )

/**
 * Full continuous HSV color studio combining non-squishing quick swatches,
 * a 2D saturation-brightness plane, a 360-degree rainbow hue bar,
 * an editable #RRGGBB hex field, and a live contrast preview badge.
 */
@Composable
fun ColorSwatchPicker(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<String> = DUO_PRESET_COLORS,
    allowAuto: Boolean = false,
    autoColor: Color? = null,
) {
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val latestCallback by rememberUpdatedState(onColorSelected)

    val initialArgb = remember(selectedColorHex) {
        QuickBallTheme.parseHexColorOrNull(selectedColorHex) ?: QuickBallTheme.parseHexColorOrNull(colors.firstOrNull().orEmpty()) ?: 0xFF00E5FF.toInt()
    }
    val initialHsv = remember { QuickBallTheme.argbToHsv(initialArgb) }

    var hue by remember { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember { mutableFloatStateOf(initialHsv.second) }
    var brightness by remember { mutableFloatStateOf(initialHsv.third) }
    var hexInput by remember {
        mutableStateOf(QuickBallTheme.formatHexRgb(initialArgb).removePrefix("#"))
    }
    var lastCommittedHex by remember { mutableStateOf("") }
    var lastDispatchTimeMs by remember { mutableLongStateOf(0L) }

    // Sync from external preference changes (e.g. clicking a preset or resetting),
    // while keeping the user's hue intact on grayscale (S == 0 or V == 0) picks.
    LaunchedEffect(selectedColorHex) {
        if (!selectedColorHex.equals("auto", ignoreCase = true) &&
            !selectedColorHex.equals(lastCommittedHex, ignoreCase = true)
        ) {
            val parsed = QuickBallTheme.parseHexColorOrNull(selectedColorHex)
            if (parsed != null) {
                val (h, s, v) = QuickBallTheme.argbToHsv(parsed)
                if (s > 0.001f && v > 0.001f) {
                    hue = h
                }
                saturation = s
                brightness = v
                hexInput = QuickBallTheme.formatHexRgb(parsed).removePrefix("#")
            }
        }
    }

    val effectiveColors = remember(colors, allowAuto) {
        if (allowAuto) listOf("auto") + colors else colors
    }

    val currentArgb = QuickBallTheme.hsvToArgb(hue, saturation, brightness)
    val currentHex = QuickBallTheme.formatHexRgb(currentArgb)
    val currentColor = Color(currentArgb)

    fun dispatchColor(force: Boolean) {
        val hex = QuickBallTheme.formatHexRgb(QuickBallTheme.hsvToArgb(hue, saturation, brightness))
        hexInput = hex.removePrefix("#")
        val now = System.currentTimeMillis()
        if (force || (now - lastDispatchTimeMs) >= COMMIT_THROTTLE_MS) {
            lastDispatchTimeMs = now
            lastCommittedHex = hex
            latestCallback(hex)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Non-squishing horizontal swatch strip with 48dp accessible touch targets
        val autoLabel = stringResource(R.string.color_picker_auto_desc)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(effectiveColors, key = { it }) { colorHex ->
                val isAuto = colorHex.equals("auto", ignoreCase = true)
                val isSelected =
                    if (isAuto) {
                        selectedColorHex.equals("auto", ignoreCase = true)
                    } else {
                        colorHex.equals(currentHex, ignoreCase = true) ||
                            colorHex.equals(selectedColorHex, ignoreCase = true)
                    }

                if (isAuto) {
                    val autoGradient =
                        Brush.linearGradient(
                            colors =
                                if (autoColor != null) {
                                    listOf(autoColor, autoColor)
                                } else {
                                    listOf(Color(0xFF00E676), Color(0xFF00E5FF))
                                },
                        )
                    val autoContentColor =
                        if (autoColor != null) {
                            if (autoColor.luminance() > 0.5f) Color.Black else Color.White
                        } else {
                            Color(0xFF003822)
                        }
                    Box(
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .semantics {
                                    contentDescription = autoLabel
                                    selected = isSelected
                                }
                                .clickable(role = Role.RadioButton) {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    lastCommittedHex = "auto"
                                    latestCallback("auto")
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(autoGradient)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color =
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_check_24),
                                    contentDescription = null,
                                    tint = autoContentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text(
                                    text = "A",
                                    color = autoContentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                } else {
                    val swatchArgb = QuickBallTheme.parseHexColorOrNull(colorHex) ?: 0xFF00E5FF.toInt()
                    val swatchColor = Color(swatchArgb)
                    val checkTint = Color(QuickBallTheme.contrastingOnColor(swatchArgb))
                    val swatchNormalized = QuickBallTheme.formatHexRgb(swatchArgb)

                    Box(
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .semantics {
                                    contentDescription = colorHex
                                    selected = isSelected
                                }
                                .clickable(role = Role.RadioButton) {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    val (h, s, v) = QuickBallTheme.argbToHsv(swatchArgb)
                                    if (s > 0.001f && v > 0.001f) {
                                        hue = h
                                    }
                                    saturation = s
                                    brightness = v
                                    hexInput = swatchNormalized.removePrefix("#")
                                    lastCommittedHex = swatchNormalized
                                    latestCallback(swatchNormalized)
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color =
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_check_24),
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2D Saturation (X) x Brightness (Y) Canvas Plane (unclipped so edge thumb halos show completely)
        val pureHueColor = Color(QuickBallTheme.hsvToArgb(hue, 1f, 1f))
        val outlineColor = MaterialTheme.colorScheme.outlineVariant
        val planeDescription = stringResource(R.string.color_picker_plane_desc)
        val hueDescription = stringResource(R.string.color_picker_hue)

        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .semantics { contentDescription = planeDescription }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            HapticUtil.performVirtualKeyHaptic(view)

                            fun applyPosition(pos: Offset) {
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                saturation = (pos.x / w).coerceIn(0f, 1f)
                                brightness = (1f - (pos.y / h)).coerceIn(0f, 1f)
                                dispatchColor(force = false)
                            }

                            applyPosition(down.position)
                            while (true) {
                                val event = awaitPointerEvent()
                                val pointer = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (pointer == null || !pointer.pressed) {
                                    dispatchColor(force = true)
                                    break
                                }
                                pointer.consume()
                                applyPosition(pointer.position)
                            }
                        }
                    },
        ) {
            val radius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            drawRoundRect(
                brush = Brush.horizontalGradient(colors = listOf(Color.White, pureHueColor)),
                cornerRadius = radius,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black)),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = outlineColor.copy(alpha = 0.6f),
                cornerRadius = radius,
                style = Stroke(width = 1.dp.toPx()),
            )

            val thumbX = (saturation * size.width).coerceIn(0f, size.width)
            val thumbY = ((1f - brightness) * size.height).coerceIn(0f, size.height)
            val center = Offset(thumbX, thumbY)
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = 12.dp.toPx(),
                center = center,
                style = Stroke(width = 3.dp.toPx()),
            )
            drawCircle(
                color = currentColor,
                radius = 10.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = center,
                style = Stroke(width = 2.5.dp.toPx()),
            )
        }

        // 360-Degree Rainbow Hue Slider (48dp touch height, 28dp track, unclipped thumb)
        val spectrumColors =
            remember {
                listOf(
                    Color(0xFFFF0000),
                    Color(0xFFFFFF00),
                    Color(0xFF00FF00),
                    Color(0xFF00FFFF),
                    Color(0xFF0000FF),
                    Color(0xFFFF00FF),
                    Color(0xFFFF0000),
                )
            }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .semantics { contentDescription = hueDescription }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            HapticUtil.performVirtualKeyHaptic(view)

                            val trackHeightPx = 28.dp.toPx()
                            val rPx = trackHeightPx / 2f

                            fun applyHue(posX: Float) {
                                val w = size.width.toFloat()
                                val span = (w - trackHeightPx).coerceAtLeast(1f)
                                val fraction = ((posX - rPx) / span).coerceIn(0f, 1f)
                                hue = (fraction * 360f).coerceIn(0f, 360f)
                                dispatchColor(force = false)
                            }

                            applyHue(down.position.x)
                            while (true) {
                                val event = awaitPointerEvent()
                                val pointer = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (pointer == null || !pointer.pressed) {
                                    dispatchColor(force = true)
                                    break
                                }
                                pointer.consume()
                                applyHue(pointer.position.x)
                            }
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = 28.dp.toPx()
                val topOffset = (size.height - trackH) / 2f
                val r = trackH / 2f
                val pillRadius = CornerRadius(r, r)
                drawRoundRect(
                    brush = Brush.horizontalGradient(colors = spectrumColors),
                    topLeft = Offset(0f, topOffset),
                    size = Size(size.width, trackH),
                    cornerRadius = pillRadius,
                )
                drawRoundRect(
                    color = outlineColor.copy(alpha = 0.5f),
                    topLeft = Offset(0f, topOffset),
                    size = Size(size.width, trackH),
                    cornerRadius = pillRadius,
                    style = Stroke(width = 1.dp.toPx()),
                )

                val thumbCenterX = ((hue / 360f) * (size.width - trackH) + r).coerceIn(r, (size.width - r).coerceAtLeast(r))
                val thumbCenter = Offset(thumbCenterX, size.height / 2f)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = r + 1.dp.toPx(),
                    center = thumbCenter,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
                drawCircle(
                    color = pureHueColor,
                    radius = r - 1.5.dp.toPx(),
                    center = thumbCenter,
                )
                drawCircle(
                    color = Color.White,
                    radius = r - 1.5.dp.toPx(),
                    center = thumbCenter,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }

        // Bottom Row: Pure Color Swatch + #RRGGBB Input + H/S/V readout
        val isHexPartialInvalid = hexInput.isNotEmpty() && hexInput.length < 6
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = 52.dp, height = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(currentColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
            )

            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val filtered =
                        raw.uppercase()
                            .removePrefix("#")
                            .filter { it in '0'..'9' || it in 'A'..'F' }
                            .take(6)
                    hexInput = filtered
                    if (filtered.length == 6) {
                        val candidate = "#$filtered"
                        val parsed = QuickBallTheme.parseHexColorOrNull(candidate)
                        if (parsed != null) {
                            val (h, s, v) = QuickBallTheme.argbToHsv(parsed)
                            if (s > 0.001f && v > 0.001f) {
                                hue = h
                            }
                            saturation = s
                            brightness = v
                            lastCommittedHex = candidate
                            latestCallback(candidate)
                        }
                    }
                },
                label = { Text(stringResource(R.string.color_picker_hex_label)) },
                supportingText = if (isHexPartialInvalid) {
                    { Text(stringResource(R.string.color_picker_hex_invalid)) }
                } else {
                    null
                },
                prefix = {
                    Text(
                        text = "#",
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                    )
                },
                isError = isHexPartialInvalid,
                singleLine = true,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(2.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${hue.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${(saturation * 100f).roundToInt()}% / ${(brightness * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
