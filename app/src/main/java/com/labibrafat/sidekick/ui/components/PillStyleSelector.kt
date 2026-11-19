package com.labibrafat.sidekick.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.labibrafat.sidekick.core.SidekickPillStyle
import kotlin.math.roundToInt

@Composable
fun PillStyleSelector(
    selectedStyle: SidekickPillStyle,
    onStyleSelected: (SidekickPillStyle) -> Unit,
    pillThickness: Float,
    onPillThicknessChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Pill Style",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Choose the docked edge handle appearance",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Carousel of Styles
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(SidekickPillStyle.entries.toTypedArray()) { style ->
                    val isSelected = style == selectedStyle
                    PillStyleItem(
                        style = style,
                        isSelected = isSelected,
                        onClick = { onStyleSelected(style) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Selected Style Description
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(selectedStyle.titleRes),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(selectedStyle.descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Thickness Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Handle Thickness",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${String.format("%.1f", pillThickness)} dp",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = pillThickness,
                    onValueChange = onPillThicknessChanged,
                    valueRange = 2f..10f,
                    steps = 15,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PillStyleItem(
    style: SidekickPillStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring(),
        label = "pillBorderColor",
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = spring(),
        label = "pillContainerColor",
    )
    val pillColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier
            .width(88.dp)
            .height(106.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isSelected) 3.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Visual Mini Preview Canvas
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 54.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                PillCanvasPreview(style = style, tintColor = pillColor)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(style.titleRes),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PillCanvasPreview(
    style: SidekickPillStyle,
    tintColor: Color,
) {
    Canvas(modifier = Modifier.size(width = 44.dp, height = 54.dp)) {
        val w = size.width
        val h = size.height

        when (style) {
            SidekickPillStyle.MIUI_ARC -> {
                val strokeWidth = 3.5.dp.toPx()
                val radius = h * 0.45f
                val sweepAngle = 108f
                drawArc(
                    color = tintColor,
                    startAngle = 126f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(w - radius * 2f + 4.dp.toPx(), (h - radius * 2f) / 2f),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth),
                )
            }

            SidekickPillStyle.IOS_CAPSULE -> {
                val capsuleW = 5.dp.toPx()
                val capsuleH = 34.dp.toPx()
                drawRoundRect(
                    color = tintColor,
                    topLeft = Offset(w - capsuleW - 3.dp.toPx(), (h - capsuleH) / 2f),
                    size = Size(capsuleW, capsuleH),
                    cornerRadius = CornerRadius(capsuleW / 2f, capsuleW / 2f),
                )
            }

            SidekickPillStyle.ANDROID_BAR -> {
                val barW = 4.dp.toPx()
                val barH = 26.dp.toPx()
                drawRoundRect(
                    color = tintColor,
                    topLeft = Offset(w - barW, (h - barH) / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }

            SidekickPillStyle.SAMSUNG_EDGE -> {
                val tabW = 9.dp.toPx()
                val tabH = 30.dp.toPx()
                val top = (h - tabH) / 2f
                val bottom = (h + tabH) / 2f
                val path = Path().apply {
                    moveTo(w, top)
                    lineTo(w - tabW + 4.dp.toPx(), top)
                    quadraticBezierTo(w - tabW, top, w - tabW, top + 4.dp.toPx())
                    lineTo(w - tabW, bottom - 4.dp.toPx())
                    quadraticBezierTo(w - tabW, bottom, w - tabW + 4.dp.toPx(), bottom)
                    lineTo(w, bottom)
                    close()
                }
                drawPath(path, color = tintColor)
            }

            SidekickPillStyle.ONEPLUS_SLIDER -> {
                val tabW = 8.dp.toPx()
                val tabH = 34.dp.toPx()
                val top = (h - tabH) / 2f
                drawRoundRect(
                    color = tintColor,
                    topLeft = Offset(w - tabW, top),
                    size = Size(tabW, tabH),
                    cornerRadius = CornerRadius(tabW / 2f, tabW / 2f),
                )
                // Center accent line
                drawLine(
                    color = Color.White.copy(alpha = 0.8f),
                    start = Offset(w - tabW / 2f, top + 8.dp.toPx()),
                    end = Offset(w - tabW / 2f, top + tabH - 8.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx(),
                )
            }

            SidekickPillStyle.NOTHING_GLYPH -> {
                val dotW = 4.dp.toPx()
                val centerH = 14.dp.toPx()
                val dotH = 4.dp.toPx()
                val gap = 3.dp.toPx()
                val top = (h - centerH) / 2f

                // Main bar
                drawRoundRect(
                    color = tintColor,
                    topLeft = Offset(w - dotW, top),
                    size = Size(dotW, centerH),
                    cornerRadius = CornerRadius(dotW / 2f, dotW / 2f),
                )
                // Top dot
                drawRoundRect(
                    color = tintColor,
                    topLeft = Offset(w - dotW, top - gap - dotH),
                    size = Size(dotW, dotH),
                    cornerRadius = CornerRadius(dotW / 2f, dotW / 2f),
                )
                // Bottom dot
                drawRoundRect(
                    color = tintColor,
                    topLeft = Offset(w - dotW, top + centerH + gap),
                    size = Size(dotW, dotH),
                    cornerRadius = CornerRadius(dotW / 2f, dotW / 2f),
                )
            }

            SidekickPillStyle.MINIMAL_DOT -> {
                val radius = 7.dp.toPx()
                drawArc(
                    color = tintColor,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w - radius, (h - radius * 2f) / 2f),
                    size = Size(radius * 2f, radius * 2f),
                )
            }
        }
    }
}
