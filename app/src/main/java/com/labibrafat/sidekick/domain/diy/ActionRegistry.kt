/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Models & Registries
 * File: ActionRegistry.kt
 * Description: Central registry providing categorised action lists for Quick Ball shortcuts and gestures.
 */

package com.labibrafat.sidekick.domain.diy

import com.labibrafat.sidekick.R

object ActionRegistry {
    data class ActionCategory(
        val titleRes: Int,
        val actions: List<Action>,
    )

    fun getCategories(): List<ActionCategory> {
        val systemNavigationActions = listOf(
            Action.Back,
            Action.Home,
            Action.RecentApps,
            Action.OpenNotifications,
            Action.OpenQuickSettings,
            Action.PowerDialog,
            Action.LockScreen,
            Action.TakeScreenshot,
        )

        val toolActions = listOf(
            Action.ToggleFlashlight,
            Action.TurnOnFlashlight,
            Action.TurnOffFlashlight,
            Action.OpenApp(),
            Action.SplitScreen,
            Action.AIAssistant,
            Action.OpenCamera,
            Action.OpenVideoCamera,
            Action.OpenQrScanner,
        )

        val soundMediaActions = listOf(
            Action.ToggleMute,
            Action.ToggleDoNotDisturb,
            Action.ToggleVibrate,
            Action.HapticVibration,
            Action.ToggleMediaVolume,
            Action.CycleSoundModes,
            Action.MediaPlayPause,
            Action.MediaNext,
            Action.MediaPrevious,
        )

        val connectivityActions = listOf(
            Action.ToggleWifi,
            Action.TurnOnWifi,
            Action.TurnOffWifi,
            Action.ToggleCellularData,
            Action.TurnOnCellularData,
            Action.TurnOffCellularData,
            Action.ToggleHotspot,
            Action.TurnOnHotspot,
            Action.TurnOffHotspot,
        )

        val displayActions = listOf(
            Action.ToggleAutoBrightness,
            Action.TurnOnAutoBrightness,
            Action.TurnOffAutoBrightness,
        )

        return listOf(
            ActionCategory(R.string.diy_category_system, systemNavigationActions),
            ActionCategory(R.string.diy_category_apps, toolActions),
            ActionCategory(R.string.diy_category_sound_media, soundMediaActions),
            ActionCategory(R.string.diy_category_connectivity, connectivityActions),
            ActionCategory(R.string.diy_category_display, displayActions),
        )
    }
}
