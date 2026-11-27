/*
 * Copyright (c) 2026 sameerasw.com / Labib Rafat
 * License: MIT License
 *
 * Feature Module: ViewModels
 * File: MainViewModel.kt
 * Description: ViewModel managing UI state, sub-menu navigation, and preferences bindings for Quick Ball.
 */

package com.labibrafat.sidekick.viewmodels

import android.app.Application
import android.content.SharedPreferences
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
    val isOverlayPermissionGranted = mutableStateOf(false)
    val isNotificationPolicyAccessGranted = mutableStateOf(false)
    val isWriteSettingsEnabled = mutableStateOf(false)
    val isShizukuPermissionGranted = mutableStateOf(false)
    val isRootPermissionGranted = mutableStateOf(false)
    val isWriteSecureSettingsEnabled = mutableStateOf(false)

    val isQuickBallEnabled = mutableStateOf(settingsRepository.isQuickBallEnabled())
    val quickBallSize = mutableFloatStateOf(settingsRepository.getQuickBallSize())
    val quickBallIdleAlpha = mutableFloatStateOf(settingsRepository.getQuickBallIdleAlpha())
    val isQuickBallAutoHide = mutableStateOf(settingsRepository.isQuickBallAutoHide())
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

    val quickBallSlot1Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(1))
    val quickBallSlot2Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(2))
    val quickBallSlot3Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(3))
    val quickBallSlot4Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(4))
    val quickBallSlot5Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(5))
    val quickBallSlot6Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(6))
    val quickBallSlot7Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(7))
    val quickBallSlot8Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(8))
    val quickBallSlot9Action = mutableStateOf(settingsRepository.getQuickBallSlotAction(9))

    val quickBallDoubleTapAction = mutableStateOf(settingsRepository.getQuickBallGestureAction("DOUBLE_TAP"))
    val quickBallTripleTapAction = mutableStateOf(settingsRepository.getQuickBallGestureAction("TRIPLE_TAP"))
    val quickBallLongPressAction = mutableStateOf(settingsRepository.getQuickBallGestureAction("LONG_PRESS"))
    val quickBallSwipeUpAction = mutableStateOf(settingsRepository.getQuickBallGestureAction("SWIPE_UP"))
    val quickBallSwipeDownAction = mutableStateOf(settingsRepository.getQuickBallGestureAction("SWIPE_DOWN"))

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
        isQuickBallAutoHide.value = value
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

    fun setQuickBallHaptic(enabled: Boolean) {
        isQuickBallHaptic.value = enabled
        settingsRepository.setQuickBallHaptic(enabled)
    }

    fun setQuickBallSlotAction(slot: Int, action: Action) {
        when (slot) {
            1 -> quickBallSlot1Action.value = action
            2 -> quickBallSlot2Action.value = action
            3 -> quickBallSlot3Action.value = action
            4 -> quickBallSlot4Action.value = action
            5 -> quickBallSlot5Action.value = action
            6 -> quickBallSlot6Action.value = action
            7 -> quickBallSlot7Action.value = action
            8 -> quickBallSlot8Action.value = action
            9 -> quickBallSlot9Action.value = action
        }
        settingsRepository.setQuickBallSlotAction(slot, action)
        SidekickService.updateQuickBallState()
    }

    fun deleteQuickBallSlot(slotIndex: Int) {
        settingsRepository.deleteQuickBallSlot(slotIndex)
        quickBallSlotCount.intValue = settingsRepository.getQuickBallSlotCount()
        quickBallSlot1Action.value = settingsRepository.getQuickBallSlotAction(1)
        quickBallSlot2Action.value = settingsRepository.getQuickBallSlotAction(2)
        quickBallSlot3Action.value = settingsRepository.getQuickBallSlotAction(3)
        quickBallSlot4Action.value = settingsRepository.getQuickBallSlotAction(4)
        quickBallSlot5Action.value = settingsRepository.getQuickBallSlotAction(5)
        quickBallSlot6Action.value = settingsRepository.getQuickBallSlotAction(6)
        quickBallSlot7Action.value = settingsRepository.getQuickBallSlotAction(7)
        quickBallSlot8Action.value = settingsRepository.getQuickBallSlotAction(8)
        quickBallSlot9Action.value = settingsRepository.getQuickBallSlotAction(9)
        SidekickService.updateQuickBallState()
    }

    fun reorderQuickBallSlots(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        val count = quickBallSlotCount.intValue
        if (fromIndex !in 1..count || toIndex !in 1..count) return

        val actions = (1..count).map { settingsRepository.getQuickBallSlotAction(it) }.toMutableList()
        val item = actions.removeAt(fromIndex - 1)
        actions.add(toIndex - 1, item)

        actions.forEachIndexed { idx, act ->
            settingsRepository.setQuickBallSlotAction(idx + 1, act)
        }
        quickBallSlot1Action.value = settingsRepository.getQuickBallSlotAction(1)
        quickBallSlot2Action.value = settingsRepository.getQuickBallSlotAction(2)
        quickBallSlot3Action.value = settingsRepository.getQuickBallSlotAction(3)
        quickBallSlot4Action.value = settingsRepository.getQuickBallSlotAction(4)
        quickBallSlot5Action.value = settingsRepository.getQuickBallSlotAction(5)
        quickBallSlot6Action.value = settingsRepository.getQuickBallSlotAction(6)
        quickBallSlot7Action.value = settingsRepository.getQuickBallSlotAction(7)
        quickBallSlot8Action.value = settingsRepository.getQuickBallSlotAction(8)
        quickBallSlot9Action.value = settingsRepository.getQuickBallSlotAction(9)
        SidekickService.updateQuickBallState()
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        isAccessibilityEnabled.value = PermissionUtils.isAccessibilityServiceEnabled(app)
        isOverlayPermissionGranted.value = PermissionUtils.canDrawOverlays(app)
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
    }

    fun setAppDynamicColor(enabled: Boolean) {
        isAppDynamicColor.value = enabled
        settingsRepository.setAppDynamicColor(enabled)
    }

    fun setAppPitchBlack(enabled: Boolean) {
        isAppPitchBlack.value = enabled
        settingsRepository.setAppPitchBlack(enabled)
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
        when (gestureKey) {
            "DOUBLE_TAP" -> quickBallDoubleTapAction.value = action
            "TRIPLE_TAP" -> quickBallTripleTapAction.value = action
            "LONG_PRESS" -> quickBallLongPressAction.value = action
            "SWIPE_UP" -> quickBallSwipeUpAction.value = action
            "SWIPE_DOWN" -> quickBallSwipeDownAction.value = action
        }
        settingsRepository.setQuickBallGestureAction(gestureKey, action)
        SidekickService.updateQuickBallState()
    }
}
