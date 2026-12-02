// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.ui.features.system

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.ui.components.sliders.ConfigSliderItem
import com.labibrafat.sidekick.ui.core.cards.IconToggleItem
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.ui.core.pickers.SegmentedPicker
import com.labibrafat.sidekick.ui.features.system.quickball.BallStyleBadge
import com.labibrafat.sidekick.ui.features.system.quickball.ConnectorStyleSample
import com.labibrafat.sidekick.ui.features.system.quickball.EdgePillSampleCanvas
import com.labibrafat.sidekick.ui.features.system.quickball.MenuConnectorStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallBallStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallColors
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconPack
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconResolver
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillColorMode
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPresetTheme
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallShortcutStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallTheme
import com.labibrafat.sidekick.ui.features.system.quickball.ShortcutStyleBadge
import com.labibrafat.sidekick.utils.HapticUtil
import com.labibrafat.sidekick.viewmodels.MainViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
internal fun StylePickerRow(
    @StringRes titleRes: Int,
    subtitle: String,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceBright,
    leadingContent: @Composable () -> Unit,
) {
    val view = LocalView.current
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable {
                HapticUtil.performUIHaptic(view)
                onClick()
            },
        headlineContent = { Text(stringResource(titleRes)) },
        supportingContent = { Text(subtitle) },
        leadingContent = leadingContent,
        colors = ListItemDefaults.colors(containerColor = containerColor),
    )
}

@Composable
private fun CustomColorBar(
    @StringRes titleRes: Int,
    hexColor: String,
    fallbackArgb: Int,
    onEditClick: () -> Unit,
) {
    val view = LocalView.current
    val parsedArgb = QuickBallTheme.parseHexColorOrNull(hexColor) ?: fallbackArgb
    val displayHex = QuickBallTheme.formatHexRgb(parsedArgb)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(parsedArgb))
                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = displayHex,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onEditClick()
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_colorize_24),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_edit_color),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
internal fun StylingSubMenu(
    viewModel: MainViewModel,
    resolvedColors: QuickBallColors,
    borderWidthDp: Float,
    onOpenSheet: (QuickBallPickerSheet) -> Unit,
) {
    SectionLabel(stringResource(R.string.quick_ball_color_mode_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val colorModes = listOf("DYNAMIC", "PRESET", "CUSTOM")
            val currentColorMode = viewModel.quickBallColorMode.value
            val modeLabels = mapOf(
                "DYNAMIC" to stringResource(R.string.quick_ball_color_mode_dynamic_short),
                "PRESET" to stringResource(R.string.quick_ball_color_mode_preset_short),
                "CUSTOM" to stringResource(R.string.quick_ball_color_mode_custom_short),
            )

            SegmentedPicker(
                items = colorModes,
                selectedItem = currentColorMode,
                onItemSelected = viewModel::setQuickBallColorMode,
                labelProvider = { modeLabels[it].orEmpty() },
                iconProvider = { mode ->
                    val iconRes = when (mode) {
                        "DYNAMIC" -> R.drawable.rounded_auto_awesome_24
                        "PRESET" -> R.drawable.rounded_palette_24
                        else -> R.drawable.rounded_colorize_24
                    }
                    Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = when (currentColorMode) {
                    "DYNAMIC" -> stringResource(R.string.quick_ball_color_mode_dynamic_sub)
                    "PRESET" -> stringResource(R.string.quick_ball_color_mode_preset_sub)
                    else -> stringResource(R.string.quick_ball_color_mode_custom_sub)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            val currentConnectorStyle = MenuConnectorStyle.fromName(viewModel.quickBallConnectorStyle.value)
            ThemeContrastPreviewStrip(
                connectorStyle = currentConnectorStyle,
                colors = resolvedColors,
                borderWidthDp = borderWidthDp,
                label = stringResource(R.string.quick_ball_theme_preview),
            )

            AnimatedVisibility(visible = currentColorMode == "PRESET", enter = expandVertically(), exit = shrinkVertically()) {
                val preset = QuickBallPresetTheme.fromName(viewModel.quickBallPresetTheme.value)
                StylePickerRow(
                    titleRes = R.string.quick_ball_preset_theme_title,
                    subtitle = preset.title,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onClick = { onOpenSheet(QuickBallPickerSheet.PRESET_THEME) },
                ) {
                    ConnectorStyleSample(
                        style = currentConnectorStyle,
                        connectorColor = Color(preset.connectorColor),
                        itemColor = Color(preset.menuColor),
                        ballColor = Color(preset.ballColor),
                        itemBorderColor = if (borderWidthDp > 0f) Color(preset.menuBorderColor) else null,
                        ballBorderColor = if (borderWidthDp > 0f) Color(preset.ballBorderColor) else null,
                        itemIconColor = Color(preset.menuIconColor),
                        ballIconColor = Color(preset.ballIconColor),
                        modifier = Modifier.size(width = 54.dp, height = 36.dp),
                    )
                }
            }

            AnimatedVisibility(visible = currentColorMode == "CUSTOM", enter = expandVertically(), exit = shrinkVertically()) {
                CustomColorBar(
                    titleRes = R.string.quick_ball_custom_color_title,
                    hexColor = viewModel.quickBallCustomColor.value,
                    fallbackArgb = resolvedColors.accentColor,
                    onEditClick = { onOpenSheet(QuickBallPickerSheet.CUSTOM_ACCENT_COLOR) },
                )
            }
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_pill_color_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val currentPillColorMode = QuickBallPillColorMode.fromName(viewModel.quickBallPillColorMode.value)
            val pillColorModes = QuickBallPillColorMode.entries.map { it.name }
            val pillColorLabels = QuickBallPillColorMode.entries.associate { it.name to stringResource(it.titleRes) }

            SegmentedPicker(
                items = pillColorModes,
                selectedItem = currentPillColorMode.name,
                onItemSelected = viewModel::setQuickBallPillColorMode,
                labelProvider = { pillColorLabels[it] ?: it },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = when (currentPillColorMode) {
                    QuickBallPillColorMode.MATCH_THEME -> stringResource(R.string.quick_ball_pill_color_match_sub)
                    QuickBallPillColorMode.HIGH_CONTRAST -> stringResource(R.string.quick_ball_pill_color_contrast_sub)
                    QuickBallPillColorMode.CUSTOM -> stringResource(R.string.quick_ball_pill_color_custom_sub)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            val currentPillStyle = QuickBallPillStyle.fromName(viewModel.quickBallPillStyle.value)
            PillContrastPreviewStrip(
                style = currentPillStyle,
                colors = resolvedColors,
                pillAlpha = viewModel.quickBallPillAlpha.floatValue,
                thicknessDp = viewModel.quickBallPillThickness.floatValue,
                edgeOffsetDp = viewModel.quickBallPillEdgeOffset.floatValue,
                borderWidthDp = borderWidthDp,
                label = stringResource(R.string.quick_ball_pill_contrast_preview),
            )

            val alphaFmt = stringResource(R.string.unit_alpha_float)
            ConfigSliderItem(
                title = stringResource(R.string.quick_ball_pill_alpha_title),
                value = viewModel.quickBallPillAlpha.floatValue.coerceIn(0.2f, 1.0f),
                onValueChange = viewModel::setQuickBallPillAlpha,
                valueRange = 0.2f..1.0f,
                steps = 7,
                increment = 0.1f,
                icon = R.drawable.rounded_visibility_24,
                valueFormatter = { String.format(Locale.getDefault(), alphaFmt, it) },
                description = stringResource(R.string.quick_ball_pill_alpha_desc),
            )

            AnimatedVisibility(visible = currentPillColorMode == QuickBallPillColorMode.CUSTOM, enter = expandVertically(), exit = shrinkVertically()) {
                CustomColorBar(
                    titleRes = R.string.quick_ball_pill_custom_color_title,
                    hexColor = viewModel.quickBallPillCustomColor.value,
                    fallbackArgb = resolvedColors.pillColor,
                    onEditClick = { onOpenSheet(QuickBallPickerSheet.CUSTOM_PILL_COLOR) },
                )
            }
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_color_section))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            val ballStyle = QuickBallBallStyle.fromName(viewModel.quickBallBallStyle.value)
            val shortcutStyle = QuickBallShortcutStyle.fromName(viewModel.quickBallShortcutStyle.value)
            val iconPack = QuickBallIconPack.fromName(viewModel.quickBallIconPack.value)
            val connectorStyle = MenuConnectorStyle.fromName(viewModel.quickBallConnectorStyle.value)

            StylePickerRow(
                titleRes = R.string.quick_ball_style_title,
                subtitle = stringResource(ballStyle.titleRes),
                onClick = { onOpenSheet(QuickBallPickerSheet.BALL_STYLE) },
            ) {
                BallStyleBadge(ballStyle, resolvedColors, borderWidthDp, modifier = Modifier.size(36.dp))
            }

            StylePickerRow(
                titleRes = R.string.quick_ball_shortcut_style_title,
                subtitle = stringResource(shortcutStyle.titleRes),
                onClick = { onOpenSheet(QuickBallPickerSheet.SHORTCUT_STYLE) },
            ) {
                ShortcutStyleBadge(
                    style = shortcutStyle,
                    colors = resolvedColors,
                    borderWidthDp = borderWidthDp,
                    iconRes = QuickBallIconResolver.resolveIcon(Action.Home, iconPack),
                    modifier = Modifier.size(36.dp),
                )
            }

            StylePickerRow(
                titleRes = R.string.quick_ball_icon_pack_title,
                subtitle = stringResource(iconPack.titleRes),
                onClick = { onOpenSheet(QuickBallPickerSheet.ICON_PACK) },
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(resolvedColors.surfaceColor)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(QuickBallIconResolver.resolveIcon(Action.Home, iconPack)),
                        contentDescription = null,
                        tint = Color(resolvedColors.contentColor),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            StylePickerRow(
                titleRes = R.string.quick_ball_connector_style,
                subtitle = stringResource(connectorStyle.titleRes),
                onClick = { onOpenSheet(QuickBallPickerSheet.CONNECTOR) },
            ) {
                ConnectorStyleSample(
                    style = connectorStyle,
                    connectorColor = Color(resolvedColors.connectorColor),
                    itemColor = Color(resolvedColors.surfaceColor),
                    ballColor = Color(resolvedColors.ballColor),
                    itemBorderColor = if (borderWidthDp > 0f) Color(resolvedColors.borderColor) else null,
                    ballBorderColor = if (borderWidthDp > 0f) Color(resolvedColors.ballBorderColor) else null,
                    itemIconColor = Color(resolvedColors.contentColor),
                    ballIconColor = Color(resolvedColors.ballIconColor),
                    modifier = Modifier.size(width = 54.dp, height = 36.dp),
                )
            }
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_border_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            IconToggleItem(
                title = stringResource(R.string.quick_ball_border_title),
                description = stringResource(R.string.quick_ball_border_desc),
                isChecked = viewModel.isQuickBallBorderEnabled.value,
                onCheckedChange = viewModel::setQuickBallBorderEnabled,
                iconRes = R.drawable.rounded_circles_24,
            )

            AnimatedVisibility(visible = viewModel.isQuickBallBorderEnabled.value, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    val dpFloatTemplate = stringResource(R.string.unit_dp_float)
                    ConfigSliderItem(
                        title = stringResource(R.string.quick_ball_border_width_title),
                        value = viewModel.quickBallBorderWidth.floatValue,
                        onValueChange = viewModel::setQuickBallBorderWidth,
                        valueRange = 0.5f..4.0f,
                        steps = 6,
                        increment = 0.5f,
                        icon = R.drawable.rounded_line_weight_24,
                        valueFormatter = { String.format(Locale.getDefault(), dpFloatTemplate, it) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun DimensionsSubMenu(viewModel: MainViewModel) {
    SectionLabel(stringResource(R.string.quick_ball_appearance_section))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            DpIntSlider(R.string.quick_ball_size_title, viewModel.quickBallSize.floatValue, viewModel::setQuickBallSize, 36f..72f, 35, R.drawable.rounded_circle_24, R.string.quick_ball_size_desc)
            AlphaSlider(viewModel.quickBallIdleAlpha.floatValue, viewModel::setQuickBallIdleAlpha, R.string.quick_ball_idle_alpha_title, R.string.quick_ball_idle_alpha_desc)
            DpIntSlider(R.string.quick_ball_radius_title, viewModel.quickBallMenuRadius.floatValue, viewModel::setQuickBallMenuRadius, 60f..140f, 0, R.drawable.rounded_circles_24, R.string.quick_ball_radius_desc)
            DpIntSlider(R.string.quick_ball_menu_size_title, viewModel.quickBallMenuSize.floatValue, viewModel::setQuickBallMenuSize, 40f..60f, 19, R.drawable.rounded_circle_24)
            DpIntSlider(R.string.quick_ball_menu_icon_size_title, viewModel.quickBallMenuIconSize.floatValue, viewModel::setQuickBallMenuIconSize, 16f..36f, 19, R.drawable.rounded_apps_24)
            DpFloatSlider(R.string.quick_ball_connector_width_title, viewModel.quickBallConnectorWidth.floatValue, viewModel::setQuickBallConnectorWidth, 1.0f..6.0f, 9, R.drawable.rounded_line_weight_24)
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_pill_section))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            DpIntSlider(R.string.quick_ball_pill_height_title, viewModel.quickBallPillHeight.floatValue, viewModel::setQuickBallPillHeight, 30f..80f, 0, R.drawable.rounded_view_headline_24, R.string.quick_ball_pill_height_desc)
            DpFloatSlider(R.string.quick_ball_pill_thickness_title, viewModel.quickBallPillThickness.floatValue, viewModel::setQuickBallPillThickness, 1.5f..6.0f, 8, R.drawable.rounded_line_weight_24, R.string.quick_ball_pill_thickness_desc)
            AlphaSlider(viewModel.quickBallPillAlpha.floatValue, viewModel::setQuickBallPillAlpha, R.string.quick_ball_pill_alpha_title, R.string.quick_ball_pill_alpha_desc)
            DpIntSlider(R.string.quick_ball_pill_touch_width_title, viewModel.quickBallPillTouchWidth.floatValue, viewModel::setQuickBallPillTouchWidth, 16f..40f, 23, R.drawable.rounded_touch_app_24, R.string.quick_ball_pill_touch_width_desc)
            DpFloatSlider(R.string.quick_ball_pill_edge_offset_title, viewModel.quickBallPillEdgeOffset.floatValue, viewModel::setQuickBallPillEdgeOffset, 0f..16f, 31, R.drawable.rounded_dock_24, R.string.quick_ball_pill_edge_offset_desc)
        }
    }
}

@Composable
private fun DpIntSlider(
    @StringRes titleRes: Int,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    @DrawableRes iconRes: Int,
    @StringRes descRes: Int? = null,
) {
    val fmt = stringResource(R.string.unit_dp_int)
    ConfigSliderItem(
        title = stringResource(titleRes),
        value = value,
        onValueChange = { onValueChange(it.roundToInt().toFloat()) },
        valueRange = range,
        steps = steps,
        increment = 1f,
        icon = iconRes,
        valueFormatter = { String.format(Locale.getDefault(), fmt, it.roundToInt()) },
        description = descRes?.let { stringResource(it) },
    )
}

@Composable
private fun DpFloatSlider(
    @StringRes titleRes: Int,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    @DrawableRes iconRes: Int,
    @StringRes descRes: Int? = null,
) {
    val fmt = stringResource(R.string.unit_dp_float)
    ConfigSliderItem(
        title = stringResource(titleRes),
        value = value,
        onValueChange = onValueChange,
        valueRange = range,
        steps = steps,
        increment = 0.5f,
        icon = iconRes,
        valueFormatter = { String.format(Locale.getDefault(), fmt, it) },
        description = descRes?.let { stringResource(it) },
    )
}

@Composable
private fun AlphaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    @StringRes titleRes: Int,
    @StringRes descRes: Int,
) {
    val fmt = stringResource(R.string.unit_alpha_float)
    ConfigSliderItem(
        title = stringResource(titleRes),
        value = value.coerceIn(0.2f, 1.0f),
        onValueChange = onValueChange,
        valueRange = 0.2f..1.0f,
        steps = 7,
        increment = 0.1f,
        icon = R.drawable.rounded_visibility_24,
        valueFormatter = { String.format(Locale.getDefault(), fmt, it) },
        description = stringResource(descRes),
    )
}

@Composable
internal fun ThemeContrastPreviewStrip(
    connectorStyle: MenuConnectorStyle,
    colors: QuickBallColors,
    borderWidthDp: Float,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Color(0xFF10131A), Color(0xFFF1F4F9), Color(colors.surfaceColor)).forEach { backdrop ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(backdrop)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    ConnectorStyleSample(
                        style = connectorStyle,
                        connectorColor = Color(colors.connectorColor),
                        itemColor = Color(colors.surfaceColor),
                        ballColor = Color(colors.ballColor),
                        itemBorderColor = if (borderWidthDp > 0f) Color(colors.borderColor) else null,
                        ballBorderColor = if (borderWidthDp > 0f) Color(colors.ballBorderColor) else null,
                        itemIconColor = Color(colors.contentColor),
                        ballIconColor = Color(colors.ballIconColor),
                        modifier = Modifier.size(width = 58.dp, height = 38.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PillContrastPreviewStrip(
    style: QuickBallPillStyle,
    colors: QuickBallColors,
    pillAlpha: Float,
    thicknessDp: Float,
    edgeOffsetDp: Float,
    borderWidthDp: Float,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Color(0xFF10131A), Color(0xFFF1F4F9), Color(colors.accentColor)).forEach { backdrop ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(backdrop),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    EdgePillSampleCanvas(
                        style = style,
                        colors = colors,
                        pillAlpha = pillAlpha,
                        thicknessDp = thicknessDp,
                        edgeOffsetDp = edgeOffsetDp,
                        borderWidthDp = borderWidthDp,
                        modifier = Modifier.size(width = 38.dp, height = 36.dp),
                    )
                }
            }
        }
    }
}
