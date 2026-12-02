// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.ui.core.pickers.ColorSwatchPicker
import com.labibrafat.sidekick.ui.core.sheets.SidekickBottomSheet

private const val TILE_COLUMNS = 3
private const val TWO_COLUMNS = 2
private val TileShape = RoundedCornerShape(16.dp)
private val SampleHeight = 70.dp

private val SamplePackPreviewActions = listOf(
    Action.Back,
    Action.Home,
    Action.TakeScreenshot,
    Action.LockScreen,
    Action.ToggleFlashlight,
)

@Composable
private fun SelectableTileCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillAlpha: Float = 0.6f,
    selectedFillAlpha: Float = 0.14f,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 12.dp,
    verticalSpacing: Dp = 8.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable () -> Unit,
) {
    val uiColors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(TileShape)
            .background(
                if (selected) uiColors.primary.copy(alpha = selectedFillAlpha)
                else uiColors.surfaceContainerHighest.copy(alpha = fillAlpha),
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) uiColors.primary else uiColors.outlineVariant.copy(alpha = 0.5f),
                shape = TileShape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        content()
    }
}

@Composable
private fun <T> PickerGridSheet(
    titleRes: Int,
    items: List<T>,
    columns: Int,
    itemKey: (T) -> Any,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    onDismissRequest: () -> Unit,
    maxHeight: Dp = 460.dp,
    titleBottomPadding: Dp = 14.dp,
    selectedFillAlpha: Float = 0.14f,
    unselectedFillAlpha: Float = 0.6f,
    tileHorizontalPadding: Dp = 10.dp,
    tileVerticalPadding: Dp = 12.dp,
    tileSpacing: Dp = 8.dp,
    tileHorizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    tileContent: @Composable (item: T, selected: Boolean) -> Unit,
) {
    val uiColors = MaterialTheme.colorScheme
    SidekickBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = uiColors.onSurface,
                modifier = Modifier.padding(bottom = titleBottomPadding),
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight),
            ) {
                items(items, key = itemKey) { item ->
                    val selected = isSelected(item)
                    SelectableTileCard(
                        selected = selected,
                        onClick = { onSelect(item) },
                        fillAlpha = unselectedFillAlpha,
                        selectedFillAlpha = selectedFillAlpha,
                        horizontalPadding = tileHorizontalPadding,
                        verticalPadding = tileVerticalPadding,
                        verticalSpacing = tileSpacing,
                        horizontalAlignment = tileHorizontalAlignment,
                    ) {
                        tileContent(item, selected)
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerTileLabel(
    text: String,
    selected: Boolean,
    compact: Boolean = false,
) {
    val uiColors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) uiColors.primary else uiColors.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun QuickBallBallStyleSheet(
    selectedStyleName: String,
    resolvedColors: QuickBallColors,
    borderWidthDp: Float,
    onStyleSelected: (QuickBallBallStyle) -> Unit,
    onDismissRequest: () -> Unit,
) {
    PickerGridSheet(
        titleRes = R.string.quick_ball_style_title,
        items = QuickBallBallStyle.entries,
        columns = TWO_COLUMNS,
        itemKey = { it.name },
        isSelected = { it.name.equals(selectedStyleName, ignoreCase = true) },
        onSelect = onStyleSelected,
        onDismissRequest = onDismissRequest,
    ) { style, selected ->
        BallStyleBadge(
            style = style,
            colors = resolvedColors,
            borderWidthDp = borderWidthDp,
            modifier = Modifier.size(50.dp),
        )
        PickerTileLabel(stringResource(style.titleRes), selected)
    }
}

@Composable
fun QuickBallShortcutStyleSheet(
    selectedStyleName: String,
    resolvedColors: QuickBallColors,
    borderWidthDp: Float,
    iconPack: QuickBallIconPack,
    onStyleSelected: (QuickBallShortcutStyle) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sampleSysIcon = remember(iconPack) { QuickBallIconResolver.resolveIcon(Action.Home, iconPack) }
    PickerGridSheet(
        titleRes = R.string.quick_ball_shortcut_style_title,
        items = QuickBallShortcutStyle.entries,
        columns = TWO_COLUMNS,
        itemKey = { it.name },
        isSelected = { it.name.equals(selectedStyleName, ignoreCase = true) },
        onSelect = onStyleSelected,
        onDismissRequest = onDismissRequest,
    ) { style, selected ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShortcutStyleBadge(
                style = style,
                colors = resolvedColors,
                borderWidthDp = borderWidthDp,
                isSampleAppTile = false,
                iconRes = sampleSysIcon,
                modifier = Modifier.size(42.dp),
            )
            ShortcutStyleBadge(
                style = style,
                colors = resolvedColors,
                borderWidthDp = borderWidthDp,
                isSampleAppTile = true,
                modifier = Modifier.size(42.dp),
            )
        }
        PickerTileLabel(stringResource(style.titleRes), selected)
    }
}

@Composable
fun QuickBallPillStyleSheet(
    selectedStyleName: String,
    resolvedColors: QuickBallColors,
    pillAlpha: Float,
    thicknessDp: Float,
    edgeOffsetDp: Float,
    borderWidthDp: Float,
    onStyleSelected: (QuickBallPillStyle) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val uiColors = MaterialTheme.colorScheme
    val mockBackdrop =
        if (QuickBallTheme.contrastingOnColor(resolvedColors.pillColor) == 0xFFFFFFFF.toInt()) {
            Color(0xFFE7ECF2)
        } else {
            Color(0xFF10131A)
        }

    PickerGridSheet(
        titleRes = R.string.quick_ball_pill_style_title,
        items = QuickBallPillStyle.entries,
        columns = TWO_COLUMNS,
        itemKey = { it.name },
        isSelected = { it.name.equals(selectedStyleName, ignoreCase = true) },
        onSelect = onStyleSelected,
        onDismissRequest = onDismissRequest,
        tileVerticalPadding = 10.dp,
        tileSpacing = 6.dp,
    ) { style, selected ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(mockBackdrop)
                .border(1.dp, uiColors.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            EdgePillSampleCanvas(
                style = style,
                colors = resolvedColors,
                pillAlpha = pillAlpha,
                thicknessDp = thicknessDp,
                edgeOffsetDp = edgeOffsetDp,
                borderWidthDp = borderWidthDp,
                modifier = Modifier.size(width = 40.dp, height = 52.dp),
            )
        }
        PickerTileLabel(stringResource(style.titleRes), selected)
    }
}

@Composable
fun QuickBallIconPackSheet(
    selectedPackName: String,
    resolvedColors: QuickBallColors,
    onPackSelected: (QuickBallIconPack) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val uiColors = MaterialTheme.colorScheme
    val plateColor = Color(resolvedColors.surfaceColor)
    val glyphColor = Color(resolvedColors.contentColor)

    PickerGridSheet(
        titleRes = R.string.quick_ball_icon_pack_title,
        items = QuickBallIconPack.entries,
        columns = 1,
        itemKey = { it.name },
        isSelected = { it.name.equals(selectedPackName, ignoreCase = true) },
        onSelect = onPackSelected,
        onDismissRequest = onDismissRequest,
        tileHorizontalPadding = 14.dp,
        tileVerticalPadding = 12.dp,
        tileSpacing = 10.dp,
        tileHorizontalAlignment = Alignment.Start,
    ) { pack, selected ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(pack.titleRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) uiColors.primary else uiColors.onSurface,
            )
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.rounded_check_24),
                    contentDescription = null,
                    tint = uiColors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SamplePackPreviewActions.forEach { sampleAction ->
                val iconRes = QuickBallIconResolver.resolveIcon(sampleAction, pack)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(plateColor)
                        .border(1.dp, uiColors.outlineVariant.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = glyphColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun QuickBallConnectorSheet(
    selectedStyleName: String,
    onStyleSelected: (MenuConnectorStyle) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    PickerGridSheet(
        titleRes = R.string.quick_ball_connector_style,
        items = MenuConnectorStyle.entries,
        columns = TILE_COLUMNS,
        itemKey = { it.name },
        isSelected = { it.name.equals(selectedStyleName, ignoreCase = true) },
        onSelect = { style ->
            onStyleSelected(style)
            onDismissRequest()
        },
        onDismissRequest = onDismissRequest,
        titleBottomPadding = 16.dp,
        selectedFillAlpha = 0.12f,
        tileHorizontalPadding = 8.dp,
        tileVerticalPadding = 8.dp,
        tileSpacing = 6.dp,
    ) { style, selected ->
        val accent = if (selected) colors.primary else colors.onSurfaceVariant
        ConnectorStyleSample(
            style = style,
            connectorColor = accent,
            itemColor = colors.surfaceContainerLow,
            ballColor = accent,
            itemBorderColor = colors.outlineVariant,
            ballBorderColor = colors.primary,
            itemIconColor = accent.copy(alpha = 0.8f),
            ballIconColor = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .height(SampleHeight),
        )
        PickerTileLabel(stringResource(style.titleRes), selected, compact = true)
    }
}

@Composable
fun QuickBallPresetThemeSheet(
    selectedThemeName: String,
    connectorStyle: MenuConnectorStyle,
    onThemeSelected: (QuickBallPresetTheme) -> Unit,
    onDismissRequest: () -> Unit,
) {
    PickerGridSheet(
        titleRes = R.string.quick_ball_preset_theme_title,
        items = QuickBallPresetTheme.entries,
        columns = TILE_COLUMNS,
        itemKey = { it.name },
        isSelected = { it.name.equals(selectedThemeName, ignoreCase = true) },
        onSelect = { theme ->
            onThemeSelected(theme)
            onDismissRequest()
        },
        onDismissRequest = onDismissRequest,
        maxHeight = 440.dp,
        titleBottomPadding = 16.dp,
        selectedFillAlpha = 0.12f,
        unselectedFillAlpha = 0.5f,
        tileHorizontalPadding = 8.dp,
        tileVerticalPadding = 8.dp,
        tileSpacing = 6.dp,
    ) { theme, selected ->
        ConnectorStyleSample(
            style = connectorStyle,
            connectorColor = Color(theme.connectorColor),
            itemColor = Color(theme.menuColor),
            ballColor = Color(theme.ballColor),
            itemBorderColor = Color(theme.menuBorderColor),
            ballBorderColor = Color(theme.ballBorderColor),
            itemIconColor = Color(theme.menuIconColor),
            ballIconColor = Color(theme.ballIconColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(SampleHeight),
        )
        PickerTileLabel(theme.title, selected, compact = true)
    }
}

@Composable
fun QuickBallCustomColorSheet(
    @StringRes titleRes: Int,
    initialHex: String,
    presetColors: List<String>,
    onColorApplied: (String) -> Unit,
    onDismissRequest: () -> Unit,
    previewContent: (@Composable (draftArgb: Int) -> Unit)? = null,
) {
    val uiColors = MaterialTheme.colorScheme
    val fallbackArgb = 0xFF00E5FF.toInt()
    val originalArgb = QuickBallTheme.parseHexColorOrNull(initialHex) ?: fallbackArgb
    val initialNormalized = QuickBallTheme.formatHexRgb(originalArgb)
    var draftHex by rememberSaveable(initialNormalized) { mutableStateOf(initialNormalized) }
    val draftArgb = QuickBallTheme.parseHexColorOrNull(draftHex)

    SidekickBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = uiColors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 22.dp)
                            .clip(CircleShape)
                            .background(Color(originalArgb))
                            .border(1.dp, uiColors.outlineVariant, CircleShape),
                    )
                    Text("→", style = MaterialTheme.typography.labelMedium, color = uiColors.onSurfaceVariant)
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 22.dp)
                            .clip(CircleShape)
                            .background(Color(draftArgb ?: originalArgb))
                            .border(1.dp, uiColors.outlineVariant, CircleShape),
                    )
                }
            }

            previewContent?.invoke(draftArgb ?: originalArgb)

            ColorSwatchPicker(
                selectedColorHex = draftHex,
                onColorSelected = { draftHex = it },
                colors = presetColors,
                allowAuto = false,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = { onColorApplied(draftHex) },
                    enabled = draftArgb != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            }
        }
    }
}
