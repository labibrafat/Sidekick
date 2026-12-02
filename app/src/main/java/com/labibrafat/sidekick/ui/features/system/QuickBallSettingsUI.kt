// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.ui.features.system

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.domain.model.AppSelection
import com.labibrafat.sidekick.ui.core.cards.FeatureCard
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.ui.core.pickers.DUO_PRESET_COLORS
import com.labibrafat.sidekick.ui.core.pickers.PILL_PRESET_COLORS
import com.labibrafat.sidekick.ui.core.sheets.AppSelectionSheet
import com.labibrafat.sidekick.ui.core.sheets.PermissionItem
import com.labibrafat.sidekick.ui.core.sheets.PermissionsBottomSheet
import com.labibrafat.sidekick.ui.core.sheets.SingleAppSelectionSheet
import com.labibrafat.sidekick.ui.core.sheets.getAppVersionInfo
import com.labibrafat.sidekick.ui.features.display.actions.GestureActionPickerSheet
import com.labibrafat.sidekick.ui.features.system.quickball.MenuConnectorStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallBallStyleSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallColors
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallConnectorSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallCustomColorSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconPack
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconPackSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillColorMode
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillStyleSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPresetTheme
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPresetThemeSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallShortcutStyleSheet
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallTheme
import com.labibrafat.sidekick.utils.HapticUtil
import com.labibrafat.sidekick.utils.PermissionUtils
import com.labibrafat.sidekick.viewmodels.MainViewModel
import kotlin.math.roundToInt

const val QUICK_BALL_FEATURE_ID = "feat_quick_ball"

enum class QuickBallSubMenu(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    @DrawableRes val iconRes: Int,
) {
    SHORTCUTS(R.string.quick_ball_menu_shortcuts_title, R.string.quick_ball_menu_shortcuts_subtitle, R.drawable.rounded_apps_24),
    GESTURES(R.string.quick_ball_menu_gestures_title, R.string.quick_ball_menu_gestures_subtitle, R.drawable.rounded_touch_app_24),
    STYLING(R.string.quick_ball_menu_styling_title, R.string.quick_ball_menu_styling_subtitle, R.drawable.rounded_palette_24),
    DIMENSIONS(R.string.quick_ball_menu_dimensions_title, R.string.quick_ball_menu_dimensions_subtitle, R.drawable.rounded_crop_portrait_24),
    BEHAVIOR(R.string.quick_ball_menu_behavior_title, R.string.quick_ball_menu_behavior_subtitle, R.drawable.rounded_settings_24),
}

internal enum class QuickBallPickerSheet {
    PRESET_THEME,
    CONNECTOR,
    BALL_STYLE,
    PILL_STYLE,
    SHORTCUT_STYLE,
    ICON_PACK,
    CUSTOM_ACCENT_COLOR,
    CUSTOM_PILL_COLOR,
}

data class QuickBallSlotEntry(
    val id: Long,
    val action: Action,
)

@Composable
internal fun rememberResolvedQuickBallColors(viewModel: MainViewModel): QuickBallColors {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    return remember(
        viewModel.quickBallColorMode.value,
        viewModel.quickBallPresetTheme.value,
        viewModel.quickBallCustomColor.value,
        viewModel.quickBallPillColorMode.value,
        viewModel.quickBallPillCustomColor.value,
        viewModel.appThemeMode.value,
        viewModel.isAppDynamicColor.value,
        viewModel.isAppPitchBlack.value,
        viewModel.isQuickBallBorderEnabled.value,
        systemDark,
    ) {
        QuickBallTheme.resolveColors(context, viewModel.settingsRepository)
    }
}

@Composable
fun QuickBallSettingsUI(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    activeSubMenu: QuickBallSubMenu? = null,
    onSubMenuChange: (QuickBallSubMenu?) -> Unit = {},
    onOpenAbout: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val resolvedQuickBallColors = rememberResolvedQuickBallColors(viewModel)
    val sheetBorderWidthDp = if (viewModel.isQuickBallBorderEnabled.value) viewModel.quickBallBorderWidth.floatValue else 0f
    val isAccessibilityEnabled = viewModel.isAccessibilityEnabled.value

    BackHandler(enabled = activeSubMenu != null) {
        onSubMenuChange(null)
    }

    var showPermissionSheet by rememberSaveable { mutableStateOf(false) }
    var activePickingSlot by rememberSaveable { mutableIntStateOf(0) }
    var slotPendingAppSelection by rememberSaveable { mutableIntStateOf(0) }
    var activePickingGesture by rememberSaveable { mutableStateOf<String?>(null) }
    var gesturePendingAppSelection by rememberSaveable { mutableStateOf<String?>(null) }
    var activeSheet by rememberSaveable { mutableStateOf<QuickBallPickerSheet?>(null) }
    var showAppSelectionSheet by rememberSaveable { mutableStateOf(false) }

    val slotCount = viewModel.quickBallSlotCount.intValue
    val currentActions = (1..slotCount).map { viewModel.getSlotAction(it) }

    var idSeed by remember { mutableLongStateOf(slotCount.toLong()) }
    var slotEntries by remember {
        mutableStateOf(
            currentActions.mapIndexed { index, action -> QuickBallSlotEntry(id = (index + 1).toLong(), action = action) },
        )
    }

    LaunchedEffect(slotCount, currentActions) {
        if (slotEntries.size != slotCount || slotEntries.map { it.action } != currentActions) {
            val newEntries = mutableListOf<QuickBallSlotEntry>()
            for (i in 0 until slotCount) {
                val act = currentActions.getOrElse(i) { Action.Back }
                val existing = slotEntries.getOrNull(i)
                if (existing != null && existing.action == act) {
                    newEntries.add(existing)
                } else {
                    idSeed += 1
                    newEntries.add(QuickBallSlotEntry(id = idSeed, action = act))
                }
            }
            slotEntries = newEntries
        }
    }

    fun updateSlotActionPreservingId(slotIndex: Int, newAction: Action) {
        val listIdx = slotIndex - 1
        if (listIdx in slotEntries.indices) {
            slotEntries = slotEntries.toMutableList().apply {
                this[listIdx] = this[listIdx].copy(action = newAction)
            }
        }
        viewModel.setQuickBallSlotAction(slotIndex, newAction)
    }

    // Hoisted above AnimatedContent so Back navigation keeps exact scroll offsets.
    val hubScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val subMenuScrollStates = QuickBallSubMenu.entries.associateWith { menu ->
        rememberSaveable(menu.name, saver = ScrollState.Saver) { ScrollState(0) }
    }

    if (showPermissionSheet) {
        val accessibilityPermission = PermissionItem(
            iconRes = R.drawable.rounded_accessibility_new_24,
            title = R.string.perm_accessibility_title,
            description = R.string.perm_accessibility_desc_common,
            dependentFeatures = listOf(R.string.feat_quick_ball_title),
            actionLabel = if (isAccessibilityEnabled) R.string.label_enabled else R.string.perm_action_enable,
            action = {
                viewModel.setQuickBallEnabled(true)
                PermissionUtils.openAccessibilitySettings(context)
            },
            isGranted = isAccessibilityEnabled,
        )
        PermissionsBottomSheet(
            featureTitle = R.string.feat_quick_ball_title,
            permissions = listOf(accessibilityPermission),
            onDismissRequest = { showPermissionSheet = false },
        )
    }

    if (activePickingSlot in 1..9) {
        GestureActionPickerSheet(
            viewModel = viewModel,
            currentAction = viewModel.getSlotAction(activePickingSlot),
            allowNone = false,
            onActionSelected = { selectedAction ->
                if (selectedAction != null) {
                    if (selectedAction is Action.OpenApp) {
                        slotPendingAppSelection = activePickingSlot
                    } else {
                        updateSlotActionPreservingId(activePickingSlot, selectedAction)
                    }
                }
                activePickingSlot = 0
            },
            onPickerClosed = { activePickingSlot = 0 },
        )
    }

    if (slotPendingAppSelection in 1..9) {
        SingleAppSelectionSheet(
            includeSelf = true,
            onDismissRequest = { slotPendingAppSelection = 0 },
            onAppSelected = { app ->
                updateSlotActionPreservingId(slotPendingAppSelection, Action.OpenApp(packageName = app.packageName))
                slotPendingAppSelection = 0
            },
        )
    }

    activePickingGesture?.let { gestureKey ->
        GestureActionPickerSheet(
            viewModel = viewModel,
            currentAction = viewModel.quickBallGestureActions[gestureKey],
            onActionSelected = { selectedAction ->
                if (selectedAction is Action.OpenApp) {
                    gesturePendingAppSelection = gestureKey
                } else {
                    viewModel.setQuickBallGestureAction(gestureKey, selectedAction)
                }
                activePickingGesture = null
            },
            onPickerClosed = { activePickingGesture = null },
        )
    }

    gesturePendingAppSelection?.let { targetGesture ->
        SingleAppSelectionSheet(
            includeSelf = true,
            onDismissRequest = { gesturePendingAppSelection = null },
            onAppSelected = { app ->
                viewModel.setQuickBallGestureAction(targetGesture, Action.OpenApp(packageName = app.packageName))
                gesturePendingAppSelection = null
            },
        )
    }

    when (activeSheet) {
        QuickBallPickerSheet.PRESET_THEME -> QuickBallPresetThemeSheet(
            selectedThemeName = viewModel.quickBallPresetTheme.value,
            connectorStyle = MenuConnectorStyle.fromName(viewModel.quickBallConnectorStyle.value),
            onThemeSelected = { theme ->
                HapticUtil.performUIHaptic(view)
                viewModel.setQuickBallPresetTheme(theme.name)
                activeSheet = null
            },
            onDismissRequest = { activeSheet = null },
        )
        QuickBallPickerSheet.CONNECTOR -> QuickBallConnectorSheet(
            selectedStyleName = viewModel.quickBallConnectorStyle.value,
            onStyleSelected = { style ->
                HapticUtil.performUIHaptic(view)
                viewModel.setQuickBallConnectorStyle(style.name)
                activeSheet = null
            },
            onDismissRequest = { activeSheet = null },
        )
        QuickBallPickerSheet.BALL_STYLE -> QuickBallBallStyleSheet(
            selectedStyleName = viewModel.quickBallBallStyle.value,
            resolvedColors = resolvedQuickBallColors,
            borderWidthDp = sheetBorderWidthDp,
            onStyleSelected = { style ->
                HapticUtil.performUIHaptic(view)
                viewModel.setQuickBallBallStyle(style.name)
                activeSheet = null
            },
            onDismissRequest = { activeSheet = null },
        )
        QuickBallPickerSheet.PILL_STYLE -> QuickBallPillStyleSheet(
            selectedStyleName = viewModel.quickBallPillStyle.value,
            resolvedColors = resolvedQuickBallColors,
            pillAlpha = viewModel.quickBallPillAlpha.floatValue,
            thicknessDp = viewModel.quickBallPillThickness.floatValue,
            edgeOffsetDp = viewModel.quickBallPillEdgeOffset.floatValue,
            borderWidthDp = sheetBorderWidthDp,
            onStyleSelected = { style ->
                HapticUtil.performUIHaptic(view)
                viewModel.setQuickBallPillStyle(style.name)
                activeSheet = null
            },
            onDismissRequest = { activeSheet = null },
        )
        QuickBallPickerSheet.SHORTCUT_STYLE -> QuickBallShortcutStyleSheet(
            selectedStyleName = viewModel.quickBallShortcutStyle.value,
            resolvedColors = resolvedQuickBallColors,
            borderWidthDp = sheetBorderWidthDp,
            iconPack = QuickBallIconPack.fromName(viewModel.quickBallIconPack.value),
            onStyleSelected = { style ->
                HapticUtil.performUIHaptic(view)
                viewModel.setQuickBallShortcutStyle(style.name)
                activeSheet = null
            },
            onDismissRequest = { activeSheet = null },
        )
        QuickBallPickerSheet.ICON_PACK -> QuickBallIconPackSheet(
            selectedPackName = viewModel.quickBallIconPack.value,
            resolvedColors = resolvedQuickBallColors,
            onPackSelected = { pack ->
                HapticUtil.performUIHaptic(view)
                viewModel.setQuickBallIconPack(pack.name)
                activeSheet = null
            },
            onDismissRequest = { activeSheet = null },
        )
        QuickBallPickerSheet.CUSTOM_ACCENT_COLOR -> {
            val isDark = QuickBallTheme.resolveIsDarkTheme(
                viewModel.appThemeMode.value,
                context.resources.configuration.uiMode,
            )
            val isPitchBlack = isDark && viewModel.isAppPitchBlack.value
            val isBorderEnabled = viewModel.isQuickBallBorderEnabled.value
            val connectorStyle = MenuConnectorStyle.fromName(viewModel.quickBallConnectorStyle.value)
            QuickBallCustomColorSheet(
                titleRes = R.string.quick_ball_custom_color_title,
                initialHex = viewModel.quickBallCustomColor.value,
                presetColors = DUO_PRESET_COLORS,
                onColorApplied = { hex ->
                    HapticUtil.performUIHaptic(view)
                    viewModel.setQuickBallCustomColor(hex)
                    activeSheet = null
                },
                onDismissRequest = { activeSheet = null },
                previewContent = { draftArgb ->
                    val draftColors = QuickBallTheme.resolveCustomAccentColors(
                        rawAccent = draftArgb,
                        isDark = isDark,
                        isPitchBlack = isPitchBlack,
                        isBorderEnabled = isBorderEnabled,
                    )
                    ThemeContrastPreviewStrip(
                        connectorStyle = connectorStyle,
                        colors = draftColors,
                        borderWidthDp = sheetBorderWidthDp,
                        label = stringResource(R.string.quick_ball_theme_preview),
                    )
                },
            )
        }
        QuickBallPickerSheet.CUSTOM_PILL_COLOR -> {
            val isDark = QuickBallTheme.resolveIsDarkTheme(
                viewModel.appThemeMode.value,
                context.resources.configuration.uiMode,
            )
            val pillStyle = QuickBallPillStyle.fromName(viewModel.quickBallPillStyle.value)
            QuickBallCustomColorSheet(
                titleRes = R.string.quick_ball_pill_custom_color_title,
                initialHex = viewModel.quickBallPillCustomColor.value,
                presetColors = PILL_PRESET_COLORS,
                onColorApplied = { hex ->
                    HapticUtil.performUIHaptic(view)
                    viewModel.setQuickBallPillCustomColor(hex)
                    activeSheet = null
                },
                onDismissRequest = { activeSheet = null },
                previewContent = { draftArgb ->
                    val (draftPill, draftBorder) = QuickBallTheme.resolvePillColors(
                        basePillColor = resolvedQuickBallColors.pillColor,
                        pillColorMode = QuickBallPillColorMode.CUSTOM,
                        pillCustomHex = QuickBallTheme.formatHexRgb(draftArgb),
                        isDark = isDark,
                        isBorderEnabled = viewModel.isQuickBallBorderEnabled.value,
                        baseBorderColor = resolvedQuickBallColors.borderColor,
                    )
                    PillContrastPreviewStrip(
                        style = pillStyle,
                        colors = resolvedQuickBallColors.copy(
                            pillColor = draftPill,
                            pillBorderColor = draftBorder,
                            pillColorMode = QuickBallPillColorMode.CUSTOM,
                        ),
                        pillAlpha = viewModel.quickBallPillAlpha.floatValue,
                        thicknessDp = viewModel.quickBallPillThickness.floatValue,
                        edgeOffsetDp = viewModel.quickBallPillEdgeOffset.floatValue,
                        borderWidthDp = sheetBorderWidthDp,
                        label = stringResource(R.string.quick_ball_pill_contrast_preview),
                    )
                },
            )
        }
        null -> Unit
    }

    if (showAppSelectionSheet) {
        AppSelectionSheet(
            onDismissRequest = { showAppSelectionSheet = false },
            onLoadApps = { _ -> viewModel.quickBallAutoHideApps.value.map { AppSelection(it, true) } },
            onSaveApps = { _, apps ->
                viewModel.setQuickBallAutoHideApps(apps.filter { it.isEnabled }.map { it.packageName }.toSet())
            },
        )
    }

    val effectivelyEnabled = viewModel.isQuickBallEnabled.value && isAccessibilityEnabled
    val activeConfiguredActions =
        currentActions +
            if (viewModel.isQuickBallGesturesEnabled.value) {
                viewModel.quickBallGestureActions.values.filterNotNull()
            } else {
                emptyList()
            }
    val needsDndPermission =
        effectivelyEnabled &&
            !viewModel.isNotificationPolicyAccessGranted.value &&
            activeConfiguredActions.any {
                it is Action.ToggleDoNotDisturb ||
                    it is Action.ToggleMute ||
                    it is Action.ToggleVibrate ||
                    it is Action.CycleSoundModes
            }
    val needsWriteSettings =
        effectivelyEnabled &&
            !viewModel.isWriteSettingsEnabled.value &&
            activeConfiguredActions.any {
                it is Action.TurnOnAutoBrightness ||
                    it is Action.TurnOffAutoBrightness ||
                    it is Action.ToggleAutoBrightness
            }

    AnimatedContent(
        targetState = activeSubMenu,
        modifier = modifier,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally { it / 3 } + fadeIn()).togetherWith(slideOutHorizontally { -it / 3 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 3 } + fadeIn()).togetherWith(slideOutHorizontally { it / 3 } + fadeOut())
            }
        },
        label = "QuickBallSubMenuTransition",
    ) { currentMenu ->
        if (currentMenu == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(hubScrollState)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FeatureCard(
                    title = stringResource(R.string.quick_ball_enable_title),
                    description = stringResource(R.string.quick_ball_enable_desc),
                    iconRes = R.drawable.rounded_touch_app_24,
                    isEnabled = effectivelyEnabled,
                    onToggle = { enabled ->
                        if (enabled && !isAccessibilityEnabled) {
                            viewModel.setQuickBallEnabled(true)
                            showPermissionSheet = true
                        } else {
                            viewModel.setQuickBallEnabled(enabled)
                        }
                    },
                    onClick = {
                        if (!isAccessibilityEnabled) {
                            viewModel.setQuickBallEnabled(true)
                            showPermissionSheet = true
                        }
                    },
                    showToggle = true,
                )

                AnimatedVisibility(visible = !isAccessibilityEnabled, enter = expandVertically(), exit = shrinkVertically()) {
                    RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                        FeatureCard(
                            title = stringResource(R.string.perm_accessibility_hub_title),
                            description = stringResource(R.string.perm_accessibility_hub_disabled),
                            iconRes = R.drawable.rounded_accessibility_new_24,
                            isEnabled = false,
                            showToggle = false,
                            onToggle = {},
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                viewModel.setQuickBallEnabled(true)
                                PermissionUtils.openAccessibilitySettings(context)
                            },
                            customTrailingContent = {
                                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                                    Text(
                                        text = stringResource(R.string.perm_accessibility_open_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            },
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            FeatureCard(
                                title = stringResource(R.string.perm_restricted_settings_title),
                                description = stringResource(R.string.perm_restricted_settings_desc),
                                iconRes = R.drawable.rounded_settings_24,
                                isEnabled = false,
                                showToggle = false,
                                onToggle = {},
                                onClick = {
                                    HapticUtil.performUIHaptic(view)
                                    PermissionUtils.openAppDetailsSettings(context)
                                },
                                customTrailingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.rounded_open_in_new_24),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = needsDndPermission || needsWriteSettings,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.perm_special_access_header),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                            if (needsDndPermission) {
                                FeatureCard(
                                    title = stringResource(R.string.perm_dnd_title),
                                    description = stringResource(R.string.perm_dnd_desc),
                                    iconRes = R.drawable.rounded_do_not_disturb_on_24,
                                    isEnabled = false,
                                    showToggle = false,
                                    onToggle = {},
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        PermissionUtils.openNotificationPolicySettings(context)
                                    },
                                    customTrailingContent = {
                                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                                            Text(
                                                text = stringResource(R.string.perm_action_grant),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    },
                                )
                            }
                            if (needsWriteSettings) {
                                FeatureCard(
                                    title = stringResource(R.string.perm_write_settings_title),
                                    description = stringResource(R.string.perm_write_settings_desc),
                                    iconRes = R.drawable.rounded_settings_24,
                                    isEnabled = false,
                                    showToggle = false,
                                    onToggle = {},
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        PermissionUtils.openWriteSettings(context)
                                    },
                                    customTrailingContent = {
                                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                                            Text(
                                                text = stringResource(R.string.perm_action_grant),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = effectivelyEnabled, enter = expandVertically(), exit = shrinkVertically()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        QuickBallLivePreview(
                            viewModel = viewModel,
                            currentActions = currentActions,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )

                        Text(
                            text = stringResource(R.string.quick_ball_categories_header),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp),
                        )

                        RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                            QuickBallSubMenu.entries.forEach { menu ->
                                val summaryBadge = when (menu) {
                                    QuickBallSubMenu.SHORTCUTS -> stringResource(R.string.quick_ball_summary_shortcuts, slotCount, 9)
                                    QuickBallSubMenu.GESTURES -> stringResource(QuickBallPillStyle.fromName(viewModel.quickBallPillStyle.value).titleRes)
                                    QuickBallSubMenu.STYLING -> when (viewModel.quickBallColorMode.value) {
                                        "DYNAMIC" -> stringResource(R.string.quick_ball_color_mode_dynamic_short)
                                        "PRESET" -> QuickBallPresetTheme.fromName(viewModel.quickBallPresetTheme.value).title
                                        else -> stringResource(R.string.quick_ball_color_mode_custom_short)
                                    }
                                    QuickBallSubMenu.DIMENSIONS -> stringResource(R.string.quick_ball_summary_ball_size, viewModel.quickBallSize.floatValue.roundToInt())
                                    QuickBallSubMenu.BEHAVIOR -> stringResource(R.string.quick_ball_summary_stash_delay, viewModel.quickBallStashDelay.longValue / 1000f)
                                }

                                FeatureCard(
                                    title = stringResource(menu.titleRes),
                                    description = stringResource(menu.subtitleRes),
                                    iconRes = menu.iconRes,
                                    isEnabled = true,
                                    showToggle = false,
                                    onToggle = {},
                                    onClick = {
                                        HapticUtil.performUIHaptic(view)
                                        onSubMenuChange(menu)
                                    },
                                    customTrailingContent = {
                                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp)) {
                                            Text(
                                                text = summaryBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                val (versionName, versionCode) = remember(context) { getAppVersionInfo(context) }
                RoundedCardContainer(spacing = 2.dp, cornerRadius = 24.dp) {
                    FeatureCard(
                        title = stringResource(R.string.about_title),
                        description = stringResource(R.string.about_version_format, versionName, versionCode),
                        iconRes = R.drawable.rounded_info_24,
                        isEnabled = true,
                        showToggle = false,
                        onToggle = {},
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            onOpenAbout()
                        },
                        customTrailingContent = {
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp)) {
                                Text(
                                    text = "v$versionName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        },
                    )
                }
            }
        } else {
            val subMenuScroll = subMenuScrollStates.getValue(currentMenu)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(subMenuScroll)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(currentMenu.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                QuickBallSubMenuContent(
                    menu = currentMenu,
                    viewModel = viewModel,
                    resolvedColors = resolvedQuickBallColors,
                    borderWidthDp = sheetBorderWidthDp,
                    slotCount = slotCount,
                    currentActions = currentActions,
                    slotEntries = slotEntries,
                    onSlotEntriesChange = { slotEntries = it },
                    onAddSlot = {
                        val nextSlot = slotCount + 1
                        idSeed += 1
                        slotEntries = slotEntries + QuickBallSlotEntry(id = idSeed, action = viewModel.getSlotAction(nextSlot))
                        viewModel.setQuickBallSlotCount(nextSlot)
                    },
                    onDeleteSlot = { index ->
                        if (index in slotEntries.indices) {
                            slotEntries = slotEntries.toMutableList().apply { removeAt(index) }
                        }
                        viewModel.deleteQuickBallSlot(index + 1)
                    },
                    onPickSlot = { activePickingSlot = it },
                    onPickGesture = { activePickingGesture = it },
                    onOpenSheet = { activeSheet = it },
                    onOpenAutoHideApps = { showAppSelectionSheet = true },
                )
            }
        }
    }
}
