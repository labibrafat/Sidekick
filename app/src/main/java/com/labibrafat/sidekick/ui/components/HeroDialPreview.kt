package com.labibrafat.sidekick.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.core.FanLayout
import com.labibrafat.sidekick.data.SidekickAction

@Composable
fun HeroDialPreview(
    actions: List<SidekickAction>,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    surfaceColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val offsets: List<Pair<Float, Float>> = remember(actions.size) {
        FanLayout.computeOffsets(actions.size, 110f, true)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            // Radial Connectors Canvas
            Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                val origin = Offset(size.width - 24.dp.toPx(), size.height / 2f)

                for (offset in offsets) {
                    val (dx, dy) = offset
                    val target = Offset(origin.x + dx.dp.toPx(), origin.y + dy.dp.toPx())
                    drawLine(
                        color = accentColor.copy(alpha = 0.35f),
                        start = origin,
                        end = target,
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Radial Action Buttons
            for ((index, offset) in offsets.withIndex()) {
                val action = actions.getOrNull(index) ?: continue
                DialActionButton(
                    action = action,
                    dx = offset.first,
                    dy = offset.second,
                    surfaceColor = surfaceColor,
                    accentColor = accentColor,
                )
            }

            // The Docked Pill Hero Anchor
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 64.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .background(accentColor),
            )
        }
    }
}

@Composable
private fun DialActionButton(
    action: SidekickAction,
    dx: Float,
    dy: Float,
    surfaceColor: Color,
    accentColor: Color,
) {
    val scale = remember { Animatable(0.7f) }

    LaunchedEffect(action.id) {
        scale.snapTo(0.75f)
        scale.animateTo(
            1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    Box(
        modifier = Modifier
            .padding(
                end = (24 - dx).coerceAtLeast(0f).dp,
                top = (180 / 2 + dy - 22).coerceAtLeast(0f).dp,
            )
            .scale(scale.value)
            .size(44.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(surfaceColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(action.iconRes),
            contentDescription = action.title,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
        )
    }
}
