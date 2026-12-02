// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.viewmodels

import android.app.Application
import android.content.SharedPreferences
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.services.SidekickService
import com.labibrafat.sidekick.utils.PermissionUtils

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val settingsRepository = SettingsRepository(application)

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            SettingsRepository.KEY_QUICK_BALL_POSITION_SIDE -> {
                quickBallPositionSide.intValue = settingsRepository.getQuickBallPositionSide()
            }
            SettingsRepository.KEY_QUICK_BALL_LANDSCAPE_POSITION_SIDE -> {
                quickBallLandscapePositionSide.intValue = settingsRepository.getQuickBallLandscapePositionSide()
            }
        }
    }

    init {
        settingsRepository.prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onCleared() {
        settingsRepository.prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onCleared()
    }

    val isAccessibilityEnabled = mutableStateOf(false)
    val isNotificationPolicyAccessGranted = mutableStateOf(false)
    val isWriteSettingsEnabled = mutableStateOf(false)

    val isQuickBallEnabled = mutableStateOf(settingsRepository.isQuickBallEnabled())
    val quickBallSize = mutableFloatStateOf(settingsRepository.getQuickBallSize())
    val quickBallIdleAlpha = mutableFloatStateOf(settingsRepository.getQuickBallIdleAlpha())
    val isQuickBallHaptic = mutableStateOf(settingsRepository.isQuickBallHaptic())
    val quickBallSlotCount = mutableIntStateOf(settingsRepository.getQuickBallSlotCount())
    val quickBallConnectorStyle = mutableStateOf(settingsRepository.getQuickBallConnectorStyle())
    val quickBallColorMode = mutableStateOf(settingsRepository.getQuickBallColorMode())
    val quickBallCustomColor = mutableStateOf(settingsRepository.getQuickBallCustomColor())
    val quickBallBallStyle = mutableStateOf(settingsRepository.getQuickBallBallStyle())
    val quickBallStashDelay = mutableLongStateOf(settingsRepository.getQuickBallStashDelay())
    val quickBallShortcutStyle = mutableStateOf(settingsRepository.getQuickBallShortcutStyle())
    val quickBallIconPack = mutableStateOf(settingsRepository.getQuickBallIconPack())
    val quickBallPresetTheme = mutableStateOf(settingsRepository.getQuickBallPresetTheme())
    val quickBallConnectorWidth = mutableFloatStateOf(settingsRepository.getQuickBallConnectorWidth())
    val quickBallMenuRadius = mutableFloatStateOf(settingsRepository.getQuickBallMenuRadius())
    val quickBallMenuSize = mutableFloatStateOf(settingsRepository.getQuickBallMenuSize())
    val quickBallMenuIconSize = mutableFloatStateOf(settingsRepository.getQuickBallMenuIconSize())
    val isQuickBallBorderEnabled = mutableStateOf(settingsRepository.isQuickBallBorderEnabled())
    val quickBallBorderWidth = mutableFloatStateOf(settingsRepository.getQuickBallBorderWidth())
    val quickBallHapticIntensity = mutableStateOf(settingsRepository.getQuickBallHapticIntensity())
    val isQuickBallFlickToSelect = mutableStateOf(settingsRepository.isQuickBallFlickToSelect())
    val isQuickBallActionHudEnabled = mutableStateOf(settingsRepository.isQuickBallActionHudEnabled())
    val quickBallActionHudDuration = mutableLongStateOf(settingsRepository.getQuickBallActionHudDuration())
    val quickBallHoldToMoveDuration = mutableLongStateOf(settingsRepository.getQuickBallHoldToMoveDuration())
    val quickBallPillStyle = mutableStateOf(settingsRepository.getQuickBallPillStyle())
    val quickBallPillColorMode = mutableStateOf(settingsRepository.getQuickBallPillColorMode())
    val quickBallPillCustomColor = mutableStateOf(settingsRepository.getQuickBallPillCustomColor())
    val quickBallPillAlpha = mutableFloatStateOf(settingsRepository.getQuickBallPillAlpha())
    val isQuickBallStickToEdge = mutableStateOf(settingsRepository.isQuickBallStickToEdge())
    val isQuickBallLockPosition = mutableStateOf(settingsRepository.isQuickBallLockPosition())
    val isQuickBallHideLandscape = mutableStateOf(settingsRepository.isQuickBallHideLandscape())
    val isQuickBallShowLockscreen = mutableStateOf(settingsRepository.isQuickBallShowLockscreen())
    val quickBallAutoHideApps = mutableStateOf(settingsRepository.getQuickBallAutoHideApps())
    val quickBallPillHeight = mutableFloatStateOf(settingsRepository.getQuickBallPillHeight())
    val quickBallPillThickness = mutableFloatStateOf(settingsRepository.getQuickBallPillThickness())
    val quickBallPillTouchWidth = mutableFloatStateOf(settingsRepository.getQuickBallPillTouchWidth())
    val quickBallPillEdgeOffset = mutableFloatStateOf(settingsRepository.getQuickBallPillEdgeOffset())
    val isQuickBallHoldToMoveEnabled = mutableStateOf(settingsRepository.isQuickBallHoldToMoveEnabled())
    val quickBallLaunchHapticCount = mutableStateOf(settingsRepository.getQuickBallLaunchHapticCount())
    val isQuickBallGesturesEnabled = mutableStateOf(settingsRepository.isQuickBallGesturesEnabled())
    val quickBallPositionSide = mutableIntStateOf(settingsRepository.getQuickBallPositionSide())
    val quickBallLandscapePositionSide = mutableIntStateOf(settingsRepository.getQuickBallLandscapePositionSide())

    val appThemeMode = mutableStateOf(settingsRepository.getAppThemeMode())
    val isAppDynamicColor = mutableStateOf(settingsRepository.isAppDynamicColor())
    val isAppPitchBlack = mutableStateOf(settingsRepository.isAppPitchBlack())

    val quickBallSlotActions = mutableStateListOf<Action>().apply {
        addAll((1..9).map { settingsRepository.getQuickBallSlotAction(it) })
    }

    val quickBallGestureActions = mutableStateMapOf<String, Action?>().apply {
        for (gestureKey in listOf("DOUBLE_TAP", "TRIPLE_TAP", "LONG_PRESS", "SWIPE_UP", "SWIPE_DOWN")) {
            this[gestureKey] = settingsRepository.getQuickBallGestureAction(gestureKey)
        }
    }

    fun getSlotAction(slot: Int): Action =
        quickBallSlotActions.getOrElse(slot - 1) { Action.Back }

    fun setQuickBallEnabled(enabled: Boolean) {
        isQuickBallEnabled.value = enabled
        settingsRepository.setQuickBallEnabled(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallSize(size: Float) {
        quickBallSize.floatValue = size
        settingsRepository.setQuickBallSize(size)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallIdleAlpha(alpha: Float) {
        quickBallIdleAlpha.floatValue = alpha
        settingsRepository.setQuickBallIdleAlpha(alpha)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallStickToEdge(value: Boolean) {
        isQuickBallStickToEdge.value = value
        settingsRepository.setQuickBallStickToEdge(value)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallLockPosition(value: Boolean) {
        isQuickBallLockPosition.value = value
        settingsRepository.setQuickBallLockPosition(value)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallHideLandscape(value: Boolean) {
        isQuickBallHideLandscape.value = value
        settingsRepository.setQuickBallHideLandscape(value)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallShowLockscreen(value: Boolean) {
        isQuickBallShowLockscreen.value = value
        settingsRepository.setQuickBallShowLockscreen(value)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallAutoHideApps(apps: Set<String>) {
        quickBallAutoHideApps.value = apps
        settingsRepository.setQuickBallAutoHideApps(apps)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallSlotCount(count: Int) {
        quickBallSlotCount.intValue = count
        settingsRepository.setQuickBallSlotCount(count)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallConnectorStyle(style: String) {
        quickBallConnectorStyle.value = style
        settingsRepository.setQuickBallConnectorStyle(style)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallColorMode(mode: String) {
        quickBallColorMode.value = mode
        settingsRepository.setQuickBallColorMode(mode)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallCustomColor(color: String) {
        quickBallCustomColor.value = color
        settingsRepository.setQuickBallCustomColor(color)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallBallStyle(style: String) {
        quickBallBallStyle.value = style
        settingsRepository.setQuickBallBallStyle(style)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallStashDelay(delay: Long) {
        quickBallStashDelay.longValue = delay
        settingsRepository.setQuickBallStashDelay(delay)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallShortcutStyle(style: String) {
        quickBallShortcutStyle.value = style
        settingsRepository.setQuickBallShortcutStyle(style)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallIconPack(pack: String) {
        quickBallIconPack.value = pack
        settingsRepository.setQuickBallIconPack(pack)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPresetTheme(theme: String) {
        quickBallPresetTheme.value = theme
        settingsRepository.setQuickBallPresetTheme(theme)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallConnectorWidth(width: Float) {
        quickBallConnectorWidth.floatValue = width
        settingsRepository.setQuickBallConnectorWidth(width)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallMenuRadius(radius: Float) {
        quickBallMenuRadius.floatValue = radius
        settingsRepository.setQuickBallMenuRadius(radius)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallMenuSize(size: Float) {
        quickBallMenuSize.floatValue = size
        settingsRepository.setQuickBallMenuSize(size)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallMenuIconSize(size: Float) {
        quickBallMenuIconSize.floatValue = size
        settingsRepository.setQuickBallMenuIconSize(size)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallBorderEnabled(enabled: Boolean) {
        isQuickBallBorderEnabled.value = enabled
        settingsRepository.setQuickBallBorderEnabled(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallBorderWidth(width: Float) {
        quickBallBorderWidth.floatValue = width
        settingsRepository.setQuickBallBorderWidth(width)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallHapticIntensity(intensity: String) {
        quickBallHapticIntensity.value = intensity
        settingsRepository.setQuickBallHapticIntensity(intensity)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallFlickToSelect(enabled: Boolean) {
        isQuickBallFlickToSelect.value = enabled
        settingsRepository.setQuickBallFlickToSelect(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallActionHudEnabled(enabled: Boolean) {
        isQuickBallActionHudEnabled.value = enabled
        settingsRepository.setQuickBallActionHudEnabled(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallActionHudDuration(duration: Long) {
        quickBallActionHudDuration.longValue = duration
        settingsRepository.setQuickBallActionHudDuration(duration)
    }

    fun setQuickBallHoldToMoveDuration(duration: Long) {
        quickBallHoldToMoveDuration.longValue = duration
        settingsRepository.setQuickBallHoldToMoveDuration(duration)
    }

    fun setQuickBallPillStyle(style: String) {
        quickBallPillStyle.value = style
        settingsRepository.setQuickBallPillStyle(style)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillColorMode(mode: String) {
        quickBallPillColorMode.value = mode
        settingsRepository.setQuickBallPillColorMode(mode)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillCustomColor(hex: String) {
        quickBallPillCustomColor.value = hex
        settingsRepository.setQuickBallPillCustomColor(hex)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillAlpha(alpha: Float) {
        quickBallPillAlpha.floatValue = alpha
        settingsRepository.setQuickBallPillAlpha(alpha)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallHaptic(enabled: Boolean) {
        isQuickBallHaptic.value = enabled
        settingsRepository.setQuickBallHaptic(enabled)
    }

    fun setQuickBallSlotAction(slot: Int, action: Action) {
        if (slot in 1..quickBallSlotActions.size) {
            quickBallSlotActions[slot - 1] = action
        }
        settingsRepository.setQuickBallSlotAction(slot, action)
        SidekickService.updateQuickBallState()
    }

    fun deleteQuickBallSlot(slotIndex: Int) {
        settingsRepository.deleteQuickBallSlot(slotIndex)
        quickBallSlotCount.intValue = settingsRepository.getQuickBallSlotCount()
        for (i in 0 until quickBallSlotActions.size) {
            quickBallSlotActions[i] = settingsRepository.getQuickBallSlotAction(i + 1)
        }
        SidekickService.updateQuickBallState()
    }

    fun reorderQuickBallSlots(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        val actions = settingsRepository.reorderQuickBallSlots(fromIndex, toIndex)
        actions.forEachIndexed { idx, act ->
            if (idx < quickBallSlotActions.size) quickBallSlotActions[idx] = act
        }
        SidekickService.updateQuickBallState()
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        isAccessibilityEnabled.value = PermissionUtils.isAccessibilityServiceEnabled(app)
        isNotificationPolicyAccessGranted.value = PermissionUtils.hasNotificationPolicyAccess(app)
        isWriteSettingsEnabled.value = PermissionUtils.canWriteSystemSettings(app)
        quickBallPositionSide.intValue = settingsRepository.getQuickBallPositionSide()
        quickBallLandscapePositionSide.intValue = settingsRepository.getQuickBallLandscapePositionSide()
        if (isAccessibilityEnabled.value && isQuickBallEnabled.value) {
            SidekickService.updateQuickBallState()
        }
    }

    fun setQuickBallHoldToMoveEnabled(enabled: Boolean) {
        isQuickBallHoldToMoveEnabled.value = enabled
        settingsRepository.setQuickBallHoldToMoveEnabled(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillEdgeOffset(offsetDp: Float) {
        quickBallPillEdgeOffset.floatValue = offsetDp
        settingsRepository.setQuickBallPillEdgeOffset(offsetDp)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallLaunchHapticCount(mode: String) {
        quickBallLaunchHapticCount.value = mode
        settingsRepository.setQuickBallLaunchHapticCount(mode)
    }

    fun setAppThemeMode(mode: String) {
        appThemeMode.value = mode
        settingsRepository.setAppThemeMode(mode)
        SidekickService.updateQuickBallState()
    }

    fun setAppDynamicColor(enabled: Boolean) {
        isAppDynamicColor.value = enabled
        settingsRepository.setAppDynamicColor(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setAppPitchBlack(enabled: Boolean) {
        isAppPitchBlack.value = enabled
        settingsRepository.setAppPitchBlack(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillHeight(height: Float) {
        quickBallPillHeight.floatValue = height
        settingsRepository.setQuickBallPillHeight(height)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillThickness(thickness: Float) {
        quickBallPillThickness.floatValue = thickness
        settingsRepository.setQuickBallPillThickness(thickness)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallPillTouchWidth(width: Float) {
        quickBallPillTouchWidth.floatValue = width
        settingsRepository.setQuickBallPillTouchWidth(width)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallGesturesEnabled(enabled: Boolean) {
        isQuickBallGesturesEnabled.value = enabled
        settingsRepository.setQuickBallGesturesEnabled(enabled)
        SidekickService.updateQuickBallState()
    }

    fun setQuickBallGestureAction(gestureKey: String, action: Action?) {
        quickBallGestureActions[gestureKey] = action
        settingsRepository.setQuickBallGestureAction(gestureKey, action)
        SidekickService.updateQuickBallState()
    }
}
