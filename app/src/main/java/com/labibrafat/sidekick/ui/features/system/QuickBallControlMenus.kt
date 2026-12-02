// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.ui.features.system

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.ui.components.sliders.ConfigSliderItem
import com.labibrafat.sidekick.ui.core.cards.IconToggleItem
import com.labibrafat.sidekick.ui.core.cards.SelectionCardItem
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.ui.core.pickers.SegmentedPicker
import com.labibrafat.sidekick.ui.features.system.quickball.EdgePillSampleCanvas
import com.labibrafat.sidekick.ui.features.system.quickball.MenuConnectorStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallBallStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallColors
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallHapticIntensity
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconPack
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconResolver
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallMenuPreview
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallShortcutStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallTheme
import com.labibrafat.sidekick.utils.AppIconUtil
import com.labibrafat.sidekick.utils.HapticUtil
import com.labibrafat.sidekick.utils.QuickBallHaptics
import com.labibrafat.sidekick.viewmodels.MainViewModel
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableItem

private val GESTURE_OPTIONS = listOf(
    "DOUBLE_TAP" to R.string.quick_ball_gesture_double_tap,
    "TRIPLE_TAP" to R.string.quick_ball_gesture_triple_tap,
    "LONG_PRESS" to R.string.quick_ball_gesture_long_press,
    "SWIPE_UP" to R.string.quick_ball_gesture_swipe_up,
    "SWIPE_DOWN" to R.string.quick_ball_gesture_swipe_down,
)

@Composable
internal fun QuickBallSubMenuContent(
    menu: QuickBallSubMenu,
    viewModel: MainViewModel,
    resolvedColors: QuickBallColors,
    borderWidthDp: Float,
    slotCount: Int,
    currentActions: List<Action>,
    slotEntries: List<QuickBallSlotEntry>,
    onSlotEntriesChange: (List<QuickBallSlotEntry>) -> Unit,
    onAddSlot: () -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onPickSlot: (Int) -> Unit,
    onPickGesture: (String) -> Unit,
    onOpenSheet: (QuickBallPickerSheet) -> Unit,
    onOpenAutoHideApps: () -> Unit,
) {
    when (menu) {
        QuickBallSubMenu.SHORTCUTS -> ShortcutsSubMenu(
            viewModel = viewModel,
            slotCount = slotCount,
            currentActions = currentActions,
            slotEntries = slotEntries,
            onSlotEntriesChange = onSlotEntriesChange,
            onAddSlot = onAddSlot,
            onDeleteSlot = onDeleteSlot,
            onPickSlot = onPickSlot,
        )
        QuickBallSubMenu.GESTURES -> GesturesSubMenu(
            viewModel = viewModel,
            resolvedColors = resolvedColors,
            borderWidthDp = borderWidthDp,
            onOpenPillStyle = { onOpenSheet(QuickBallPickerSheet.PILL_STYLE) },
            onPickGesture = onPickGesture,
        )
        QuickBallSubMenu.STYLING -> StylingSubMenu(
            viewModel = viewModel,
            resolvedColors = resolvedColors,
            borderWidthDp = borderWidthDp,
            onOpenSheet = onOpenSheet,
        )
        QuickBallSubMenu.DIMENSIONS -> DimensionsSubMenu(viewModel = viewModel)
        QuickBallSubMenu.BEHAVIOR -> BehaviorSubMenu(
            viewModel = viewModel,
            onOpenAutoHideApps = onOpenAutoHideApps,
        )
    }
}

@Composable
private fun ShortcutsSubMenu(
    viewModel: MainViewModel,
    slotCount: Int,
    currentActions: List<Action>,
    slotEntries: List<QuickBallSlotEntry>,
    onSlotEntriesChange: (List<QuickBallSlotEntry>) -> Unit,
    onAddSlot: () -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onPickSlot: (Int) -> Unit,
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.quick_ball_slots_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.quick_ball_slot_counter, slotCount, 9),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    QuickBallLivePreview(
        viewModel = viewModel,
        currentActions = currentActions,
        modifier = Modifier.padding(vertical = 4.dp),
    )

    val slotIconPack = QuickBallIconPack.fromName(viewModel.quickBallIconPack.value)
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ReorderableColumn(
                list = slotEntries,
                onSettle = { from, to ->
                    if (from != to) {
                        val updated = slotEntries.toMutableList().apply { add(to, removeAt(from)) }
                        onSlotEntriesChange(updated)
                        viewModel.reorderQuickBallSlots(from + 1, to + 1)
                    }
                },
                onMove = { HapticUtil.performUIHaptic(view) },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) { index, entry, isDragging ->
                key(entry.id) {
                    ReorderableItem {
                        QuickBallSlotRow(
                            slotIndex = index + 1,
                            action = entry.action,
                            iconPack = slotIconPack,
                            isDragging = isDragging,
                            dragHandleModifier = Modifier.draggableHandle(),
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                onPickSlot(index + 1)
                            },
                            onDelete = if (slotCount > 2) {
                                {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    onDeleteSlot(index)
                                }
                            } else null,
                        )
                    }
                }
            }

            if (slotCount < 9) {
                Button(
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        onAddSlot()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Icon(painter = painterResource(R.drawable.rounded_add_24), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.quick_ball_add_slot))
                }
            }
        }
    }
}

@Composable
private fun GesturesSubMenu(
    viewModel: MainViewModel,
    resolvedColors: QuickBallColors,
    borderWidthDp: Float,
    onOpenPillStyle: () -> Unit,
    onPickGesture: (String) -> Unit,
) {
    SectionLabel(stringResource(R.string.quick_ball_pill_style_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        val currentPillStyle = QuickBallPillStyle.fromName(viewModel.quickBallPillStyle.value)
        StylePickerRow(
            titleRes = currentPillStyle.titleRes,
            subtitle = stringResource(currentPillStyle.descRes),
            onClick = onOpenPillStyle,
        ) {
            val badgeBg =
                if (QuickBallTheme.contrastingOnColor(resolvedColors.pillColor) == 0xFFFFFFFF.toInt()) {
                    Color(0xFFE7ECF2)
                } else {
                    Color(0xFF10131A)
                }
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.CenterEnd,
            ) {
                EdgePillSampleCanvas(
                    style = currentPillStyle,
                    colors = resolvedColors,
                    pillAlpha = viewModel.quickBallPillAlpha.floatValue,
                    thicknessDp = viewModel.quickBallPillThickness.floatValue,
                    edgeOffsetDp = viewModel.quickBallPillEdgeOffset.floatValue,
                    borderWidthDp = borderWidthDp,
                    modifier = Modifier.size(width = 38.dp, height = 40.dp),
                )
            }
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_gestures_section))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            IconToggleItem(
                title = stringResource(R.string.quick_ball_gestures_enable_title),
                description = stringResource(R.string.quick_ball_gestures_enable_desc),
                isChecked = viewModel.isQuickBallGesturesEnabled.value,
                onCheckedChange = viewModel::setQuickBallGesturesEnabled,
                iconRes = R.drawable.rounded_touch_app_24,
            )

            AnimatedVisibility(visible = viewModel.isQuickBallGesturesEnabled.value, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    GESTURE_OPTIONS.forEach { (key, titleRes) ->
                        QuickBallGestureRow(
                            gestureTitle = stringResource(titleRes),
                            action = viewModel.quickBallGestureActions[key],
                            onClick = { onPickGesture(key) },
                        )
                    }
                }
            }
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_flick_to_select_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            IconToggleItem(
                title = stringResource(R.string.quick_ball_flick_to_select_title),
                description = stringResource(R.string.quick_ball_flick_to_select_desc),
                isChecked = viewModel.isQuickBallFlickToSelect.value,
                onCheckedChange = viewModel::setQuickBallFlickToSelect,
                iconRes = R.drawable.rounded_touch_app_24,
            )
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_hold_to_move_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            IconToggleItem(
                title = stringResource(R.string.quick_ball_hold_to_move_title),
                description = stringResource(R.string.quick_ball_hold_to_move_desc),
                isChecked = viewModel.isQuickBallHoldToMoveEnabled.value,
                onCheckedChange = viewModel::setQuickBallHoldToMoveEnabled,
                iconRes = R.drawable.rounded_drag_handle_24,
            )

            AnimatedVisibility(visible = viewModel.isQuickBallHoldToMoveEnabled.value, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    val secCompactFmt = stringResource(R.string.unit_seconds_compact)
                    ConfigSliderItem(
                        title = stringResource(R.string.quick_ball_hold_to_move_duration_title),
                        value = viewModel.quickBallHoldToMoveDuration.longValue / 1000f,
                        onValueChange = { viewModel.setQuickBallHoldToMoveDuration((it * 1000.0).roundToLong()) },
                        valueRange = 0.2f..1.2f,
                        steps = 9,
                        increment = 0.1f,
                        icon = R.drawable.rounded_timer_24,
                        valueFormatter = { String.format(Locale.getDefault(), secCompactFmt, it) },
                        description = stringResource(R.string.quick_ball_hold_to_move_duration_desc),
                    )
                }
            }
        }
    }
}

@Composable
private fun BehaviorSubMenu(
    viewModel: MainViewModel,
    onOpenAutoHideApps: () -> Unit,
) {
    val context = LocalContext.current

    SectionLabel(stringResource(R.string.quick_ball_behavior_section))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            val secFloatFmt = stringResource(R.string.unit_seconds_float)
            ConfigSliderItem(
                title = stringResource(R.string.quick_ball_stash_delay_title),
                value = viewModel.quickBallStashDelay.longValue / 1000f,
                onValueChange = { viewModel.setQuickBallStashDelay((it * 1000.0).roundToLong()) },
                valueRange = 0.5f..5.0f,
                steps = 8,
                increment = 0.5f,
                icon = R.drawable.rounded_timer_24,
                valueFormatter = { String.format(Locale.getDefault(), secFloatFmt, it) },
                description = stringResource(R.string.quick_ball_stash_delay_desc),
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            )
            IconToggleItem(
                title = stringResource(R.string.quick_ball_action_hud_title),
                description = stringResource(R.string.quick_ball_action_hud_desc),
                isChecked = viewModel.isQuickBallActionHudEnabled.value,
                onCheckedChange = viewModel::setQuickBallActionHudEnabled,
                iconRes = R.drawable.rounded_notifications_24,
            )
            AnimatedVisibility(visible = viewModel.isQuickBallActionHudEnabled.value, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    ConfigSliderItem(
                        title = stringResource(R.string.quick_ball_action_hud_duration_title),
                        value = viewModel.quickBallActionHudDuration.longValue / 1000f,
                        onValueChange = { viewModel.setQuickBallActionHudDuration((it * 1000.0).roundToLong()) },
                        valueRange = 1.0f..5.0f,
                        steps = 7,
                        increment = 0.5f,
                        icon = R.drawable.rounded_timer_24,
                        valueFormatter = { String.format(Locale.getDefault(), secFloatFmt, it) },
                    )
                }
            }
        }
    }

    SectionLabel(stringResource(R.string.settings_section_other))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            IconToggleItem(
                title = stringResource(R.string.quick_ball_stick_to_edge_title),
                description = stringResource(R.string.quick_ball_stick_to_edge_desc),
                isChecked = viewModel.isQuickBallStickToEdge.value,
                onCheckedChange = viewModel::setQuickBallStickToEdge,
                iconRes = R.drawable.rounded_dock_24,
            )
            IconToggleItem(
                title = stringResource(R.string.quick_ball_lock_position_title),
                description = stringResource(R.string.quick_ball_lock_position_desc),
                isChecked = viewModel.isQuickBallLockPosition.value,
                onCheckedChange = viewModel::setQuickBallLockPosition,
                iconRes = R.drawable.rounded_lock_clock_24,
            )
            IconToggleItem(
                title = stringResource(R.string.quick_ball_hide_landscape_title),
                description = stringResource(R.string.quick_ball_hide_landscape_desc),
                isChecked = viewModel.isQuickBallHideLandscape.value,
                onCheckedChange = viewModel::setQuickBallHideLandscape,
                iconRes = R.drawable.rounded_mobile_rotate_24,
            )
            IconToggleItem(
                title = stringResource(R.string.quick_ball_show_lockscreen_title),
                description = stringResource(R.string.quick_ball_show_lockscreen_desc),
                isChecked = viewModel.isQuickBallShowLockscreen.value,
                onCheckedChange = viewModel::setQuickBallShowLockscreen,
                iconRes = R.drawable.rounded_lock_clock_24,
            )
        }
    }

    SectionLabel(stringResource(R.string.quick_ball_auto_hide_apps_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        val autoHideCount = viewModel.quickBallAutoHideApps.value.size
        SelectionCardItem(
            title = stringResource(R.string.quick_ball_auto_hide_apps_title),
            description = if (autoHideCount > 0) {
                pluralStringResource(R.plurals.quick_ball_auto_hide_apps_count, autoHideCount, autoHideCount)
            } else {
                stringResource(R.string.quick_ball_auto_hide_apps_desc)
            },
            iconRes = R.drawable.rounded_apps_24,
            onClick = onOpenAutoHideApps,
        )
    }

    SectionLabel(stringResource(R.string.quick_ball_haptic_intensity_title))
    RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconToggleItem(
                title = stringResource(R.string.quick_ball_vibration_title),
                description = stringResource(R.string.quick_ball_vibration_desc),
                isChecked = viewModel.isQuickBallHaptic.value,
                onCheckedChange = viewModel::setQuickBallHaptic,
                iconRes = R.drawable.rounded_mobile_vibrate_24,
            )

            AnimatedVisibility(visible = viewModel.isQuickBallHaptic.value, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val currentIntensity = QuickBallHapticIntensity.fromName(viewModel.quickBallHapticIntensity.value)
                    val hapticLevels = QuickBallHapticIntensity.entries
                    val hapticLabels = hapticLevels.associateWith { stringResource(it.titleRes) }

                    SegmentedPicker(
                        items = hapticLevels,
                        selectedItem = currentIntensity,
                        onItemSelected = { intensity ->
                            viewModel.setQuickBallHapticIntensity(intensity.name)
                            QuickBallHaptics.previewIntensity(context, intensity.name)
                        },
                        labelProvider = { hapticLabels[it].orEmpty() },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )

                    Text(
                        text = stringResource(R.string.quick_ball_launch_haptic_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )

                    val launchModes = listOf("NONE", "SINGLE", "DOUBLE")
                    val launchLabels = mapOf(
                        "NONE" to stringResource(R.string.quick_ball_launch_haptic_none),
                        "SINGLE" to stringResource(R.string.quick_ball_launch_haptic_single),
                        "DOUBLE" to stringResource(R.string.quick_ball_launch_haptic_double),
                    )

                    SegmentedPicker(
                        items = launchModes,
                        selectedItem = viewModel.quickBallLaunchHapticCount.value,
                        onItemSelected = { mode ->
                            viewModel.setQuickBallLaunchHapticCount(mode)
                            QuickBallHaptics.previewLaunchCount(context, mode)
                        },
                        labelProvider = { launchLabels[it].orEmpty() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuickBallLivePreview(
    viewModel: MainViewModel,
    currentActions: List<Action>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isPreviewOnRight = if (isLandscape) {
        viewModel.quickBallLandscapePositionSide.intValue == 0
    } else {
        viewModel.quickBallPositionSide.intValue == 0
    }
    val resolvedColors = rememberResolvedQuickBallColors(viewModel)
    val connectorStyle = MenuConnectorStyle.fromName(viewModel.quickBallConnectorStyle.value)
    val currentShortcutStyle = QuickBallShortcutStyle.fromName(viewModel.quickBallShortcutStyle.value)
    val currentIconPack = QuickBallIconPack.fromName(viewModel.quickBallIconPack.value)
    val currentBallStyle = QuickBallBallStyle.fromName(viewModel.quickBallBallStyle.value)
    val effectiveBallFill = QuickBallTheme.resolveBallFillColor(resolvedColors, currentBallStyle)
    val effectiveBallIcon = QuickBallTheme.resolveBallIconColor(resolvedColors, currentBallStyle)

    QuickBallMenuPreview(
        actions = currentActions,
        connectorStyle = connectorStyle,
        connectorColor = Color(resolvedColors.connectorColor),
        connectorWidthDp = viewModel.quickBallConnectorWidth.floatValue,
        ballSizeDp = viewModel.quickBallSize.floatValue,
        buttonSizeDp = viewModel.quickBallMenuSize.floatValue,
        menuRadiusDp = viewModel.quickBallMenuRadius.floatValue,
        iconSizeDp = viewModel.quickBallMenuIconSize.floatValue,
        ballColor = Color(effectiveBallFill),
        ballIconColor = Color(effectiveBallIcon),
        buttonColor = Color(resolvedColors.surfaceColor),
        buttonIconColor = Color(resolvedColors.contentColor),
        isBorderEnabled = viewModel.isQuickBallBorderEnabled.value,
        borderWidthDp = viewModel.quickBallBorderWidth.floatValue,
        borderColor = Color(resolvedColors.borderColor),
        ballBorderColor = Color(resolvedColors.ballBorderColor),
        shortcutStyle = currentShortcutStyle,
        iconPack = currentIconPack,
        ballStyle = currentBallStyle,
        resolvedColors = resolvedColors,
        isOnRight = isPreviewOnRight,
        modifier = modifier,
    )
}

@Composable
private fun rememberAppDisplayMeta(action: Action?): Pair<String?, ImageBitmap?> {
    val context = LocalContext.current
    var meta by remember(action) { mutableStateOf<Pair<String?, ImageBitmap?>>(null to null) }

    LaunchedEffect(action) {
        if (action is Action.OpenApp && action.packageName.isNotBlank()) {
            meta = withContext(Dispatchers.IO) {
                val info = AppIconUtil.loadAppDisplayMeta(context, action.packageName)
                if (info != null) info.label to info.icon else null to null
            }
        } else {
            meta = null to null
        }
    }
    return meta
}

@Composable
private fun QuickBallSlotRow(
    slotIndex: Int,
    action: Action,
    iconPack: QuickBallIconPack,
    isDragging: Boolean,
    dragHandleModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val (appLabel, appBitmap) = rememberAppDisplayMeta(action)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest
                else MaterialTheme.colorScheme.surfaceBright,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(modifier = dragHandleModifier, onClick = {}) {
            Icon(
                painter = painterResource(R.drawable.rounded_drag_handle_24),
                contentDescription = stringResource(R.string.content_desc_drag_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .size(24.dp)
                .background(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$slotIndex",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (action is Action.OpenApp && appBitmap != null) {
            Image(bitmap = appBitmap, contentDescription = null, modifier = Modifier.size(24.dp))
        } else {
            Icon(
                painter = painterResource(QuickBallIconResolver.resolveIcon(action, iconPack)),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = appLabel ?: stringResource(action.title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.rounded_remove_24),
                    contentDescription = stringResource(R.string.quick_ball_delete_slot, slotIndex),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickBallGestureRow(
    gestureTitle: String,
    action: Action?,
    onClick: () -> Unit,
) {
    val (appLabel, appBitmap) = rememberAppDisplayMeta(action)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = gestureTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = when {
                    appLabel != null -> appLabel
                    action != null -> stringResource(action.title)
                    else -> stringResource(R.string.quick_ball_gesture_none)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (action is Action.OpenApp && appBitmap != null) {
            Image(bitmap = appBitmap, contentDescription = null, modifier = Modifier.size(24.dp))
        } else if (action != null) {
            Icon(
                painter = painterResource(action.icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
