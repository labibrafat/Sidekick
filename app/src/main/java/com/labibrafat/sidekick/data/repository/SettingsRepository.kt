/*
 * Copyright (c) 2026 sameerasw.com / Labib Rafat
 * License: MIT License
 *
 * Feature Module: Data & Repository Layer
 * File: SettingsRepository.kt
 * Description: Data repository managing preferences and SharedPreferences state for Quick Ball.
 */

package com.labibrafat.sidekick.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.domain.diy.ActionGsonAdapter

class SettingsRepository(context: Context) {
    val prefs: SharedPreferences =
        context.getSharedPreferences("sidekick_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_QUICK_BALL_ENABLED = "quick_ball_enabled"
        const val KEY_QUICK_BALL_SIZE = "quick_ball_size"
        const val KEY_QUICK_BALL_IDLE_ALPHA = "quick_ball_idle_alpha"
        const val KEY_QUICK_BALL_AUTO_HIDE = "quick_ball_auto_hide"
        const val KEY_QUICK_BALL_HAPTIC = "quick_ball_haptic"
        const val KEY_QUICK_BALL_POSITION_Y = "quick_ball_position_y"
        const val KEY_QUICK_BALL_POSITION_SIDE = "quick_ball_position_side"
        const val KEY_QUICK_BALL_SLOT_COUNT = "quick_ball_slot_count"
        const val KEY_QUICK_BALL_CONNECTOR_STYLE = "quick_ball_connector_style"
        const val KEY_QUICK_BALL_COLOR_MODE = "quick_ball_color_mode"
        const val KEY_QUICK_BALL_PRESET_THEME = "quick_ball_preset_theme"
        const val KEY_QUICK_BALL_CUSTOM_COLOR = "quick_ball_custom_color"
        const val KEY_QUICK_BALL_BALL_STYLE = "quick_ball_ball_style"
        const val KEY_QUICK_BALL_STASH_DELAY = "quick_ball_stash_delay"
        const val KEY_QUICK_BALL_SHORTCUT_STYLE = "quick_ball_shortcut_style"
        const val KEY_QUICK_BALL_ICON_PACK = "quick_ball_icon_pack"
        const val KEY_QUICK_BALL_MENU_RADIUS = "quick_ball_menu_radius"
        const val KEY_QUICK_BALL_MENU_SIZE = "quick_ball_menu_size"
        const val KEY_QUICK_BALL_MENU_ICON_SIZE = "quick_ball_menu_icon_size"
        const val KEY_QUICK_BALL_CONNECTOR_WIDTH = "quick_ball_connector_width"
        const val KEY_QUICK_BALL_BORDER_ENABLED = "quick_ball_border_enabled"
        const val KEY_QUICK_BALL_BORDER_WIDTH = "quick_ball_border_width"
        const val KEY_QUICK_BALL_HAPTIC_INTENSITY = "quick_ball_haptic_intensity"
        const val KEY_QUICK_BALL_STICK_TO_EDGE = "quick_ball_stick_to_edge"
        const val KEY_QUICK_BALL_LOCK_POSITION = "quick_ball_lock_position"
        const val KEY_QUICK_BALL_HIDE_LANDSCAPE = "quick_ball_hide_landscape"
        const val KEY_QUICK_BALL_SHOW_LOCKSCREEN = "quick_ball_show_lockscreen"
        const val KEY_QUICK_BALL_AUTO_HIDE_APPS = "quick_ball_auto_hide_apps"
        const val KEY_QUICK_BALL_PILL_HEIGHT = "quick_ball_pill_height"
        const val KEY_QUICK_BALL_PILL_THICKNESS = "quick_ball_pill_thickness"
        const val KEY_QUICK_BALL_PILL_TOUCH_WIDTH = "quick_ball_pill_touch_width"
        const val KEY_QUICK_BALL_GESTURES_ENABLED = "quick_ball_gestures_enabled"
        const val KEY_QUICK_BALL_FLICK_TO_SELECT = "quick_ball_flick_to_select"
        const val KEY_QUICK_BALL_ACTION_HUD_ENABLED = "quick_ball_action_hud_enabled"
        const val KEY_QUICK_BALL_ACTION_HUD_DURATION = "quick_ball_action_hud_duration"
        const val KEY_QUICK_BALL_HOLD_TO_MOVE_DURATION = "quick_ball_hold_to_move_duration"
        const val KEY_QUICK_BALL_PILL_STYLE = "quick_ball_pill_style"
        const val KEY_QUICK_BALL_LANDSCAPE_POSITION_Y = "quick_ball_landscape_position_y"
        const val KEY_QUICK_BALL_LANDSCAPE_POSITION_SIDE = "quick_ball_landscape_position_side"
        const val KEY_QUICK_BALL_HOLD_TO_MOVE_ENABLED = "quick_ball_hold_to_move_enabled"
        const val KEY_QUICK_BALL_PILL_EDGE_OFFSET = "quick_ball_pill_edge_offset"
        const val KEY_QUICK_BALL_LAUNCH_HAPTIC_COUNT = "quick_ball_launch_haptic_count"
        const val KEY_APP_THEME_MODE = "app_theme_mode"
        const val KEY_APP_DYNAMIC_COLOR = "app_dynamic_color"
        const val KEY_APP_PITCH_BLACK = "app_pitch_black"
    }

    private fun getBoolean(key: String, def: Boolean): Boolean = prefs.getBoolean(key, def)
    private fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    private fun getFloat(key: String, def: Float): Float = prefs.getFloat(key, def)
    private fun putFloat(key: String, value: Float) = prefs.edit().putFloat(key, value).apply()
    private fun getInt(key: String, def: Int): Int = prefs.getInt(key, def)
    private fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    private fun getLong(key: String, def: Long): Long = prefs.getLong(key, def)
    private fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()
    private fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()

    fun isQuickBallEnabled(): Boolean = getBoolean(KEY_QUICK_BALL_ENABLED, false)
    fun setQuickBallEnabled(enabled: Boolean) = putBoolean(KEY_QUICK_BALL_ENABLED, enabled)

    fun getQuickBallSize(): Float = getFloat(KEY_QUICK_BALL_SIZE, 48f)
    fun setQuickBallSize(size: Float) = putFloat(KEY_QUICK_BALL_SIZE, size)

    fun getQuickBallIdleAlpha(): Float = getFloat(KEY_QUICK_BALL_IDLE_ALPHA, 0.4f)
    fun setQuickBallIdleAlpha(alpha: Float) = putFloat(KEY_QUICK_BALL_IDLE_ALPHA, alpha)

    fun isQuickBallAutoHide(): Boolean = isQuickBallStickToEdge()
    fun setQuickBallAutoHide(autoHide: Boolean) = setQuickBallStickToEdge(autoHide)

    fun isQuickBallStickToEdge(): Boolean = getBoolean(KEY_QUICK_BALL_STICK_TO_EDGE, true)
    fun setQuickBallStickToEdge(value: Boolean) = putBoolean(KEY_QUICK_BALL_STICK_TO_EDGE, value)

    fun isQuickBallLockPosition(): Boolean = getBoolean(KEY_QUICK_BALL_LOCK_POSITION, false)
    fun setQuickBallLockPosition(value: Boolean) = putBoolean(KEY_QUICK_BALL_LOCK_POSITION, value)

    fun isQuickBallHideLandscape(): Boolean = getBoolean(KEY_QUICK_BALL_HIDE_LANDSCAPE, false)
    fun setQuickBallHideLandscape(value: Boolean) = putBoolean(KEY_QUICK_BALL_HIDE_LANDSCAPE, value)

    fun isQuickBallShowLockscreen(): Boolean = getBoolean(KEY_QUICK_BALL_SHOW_LOCKSCREEN, false)
    fun setQuickBallShowLockscreen(value: Boolean) = putBoolean(KEY_QUICK_BALL_SHOW_LOCKSCREEN, value)

    fun getQuickBallAutoHideApps(): Set<String> = prefs.getStringSet(KEY_QUICK_BALL_AUTO_HIDE_APPS, emptySet()) ?: emptySet()
    fun setQuickBallAutoHideApps(apps: Set<String>) = prefs.edit().putStringSet(KEY_QUICK_BALL_AUTO_HIDE_APPS, apps).apply()

    fun getQuickBallConnectorStyle(): String = prefs.getString(KEY_QUICK_BALL_CONNECTOR_STYLE, "DOTTED") ?: "DOTTED"
    fun setQuickBallConnectorStyle(style: String) = putString(KEY_QUICK_BALL_CONNECTOR_STYLE, style)

    fun getQuickBallMenuRadius(): Float = getFloat(KEY_QUICK_BALL_MENU_RADIUS, 90f)
    fun setQuickBallMenuRadius(radius: Float) = putFloat(KEY_QUICK_BALL_MENU_RADIUS, radius)

    fun getQuickBallMenuSize(): Float = getFloat(KEY_QUICK_BALL_MENU_SIZE, 48f)
    fun setQuickBallMenuSize(size: Float) = putFloat(KEY_QUICK_BALL_MENU_SIZE, size)

    fun getQuickBallPillHeight(): Float = getFloat(KEY_QUICK_BALL_PILL_HEIGHT, 48f)
    fun setQuickBallPillHeight(height: Float) = putFloat(KEY_QUICK_BALL_PILL_HEIGHT, height)

    fun getQuickBallPillThickness(): Float = getFloat(KEY_QUICK_BALL_PILL_THICKNESS, 3f)
    fun setQuickBallPillThickness(thickness: Float) = putFloat(KEY_QUICK_BALL_PILL_THICKNESS, thickness)

    fun getQuickBallPillTouchWidth(): Float = getFloat(KEY_QUICK_BALL_PILL_TOUCH_WIDTH, 24f)
    fun setQuickBallPillTouchWidth(width: Float) = putFloat(KEY_QUICK_BALL_PILL_TOUCH_WIDTH, width)

    fun isQuickBallGesturesEnabled(): Boolean = getBoolean(KEY_QUICK_BALL_GESTURES_ENABLED, true)
    fun setQuickBallGesturesEnabled(value: Boolean) = putBoolean(KEY_QUICK_BALL_GESTURES_ENABLED, value)

    fun getQuickBallSlotCount(): Int = getInt(KEY_QUICK_BALL_SLOT_COUNT, 5).coerceIn(1, 9)
    fun setQuickBallSlotCount(count: Int) = putInt(KEY_QUICK_BALL_SLOT_COUNT, count.coerceIn(1, 9))

    fun deleteQuickBallSlot(slotIndex: Int) {
        val currentCount = getQuickBallSlotCount()
        if (currentCount <= 1 || slotIndex !in 1..currentCount) return
        val editor = prefs.edit()
        for (k in slotIndex until currentCount) {
            val nextAction = getQuickBallSlotAction(k + 1)
            editor.putString("quick_ball_slot_$k", ActionGsonAdapter.toJson(nextAction))
        }
        editor.remove("quick_ball_slot_$currentCount")
        editor.putInt(KEY_QUICK_BALL_SLOT_COUNT, currentCount - 1)
        editor.apply()
    }

    fun getQuickBallColorMode(): String = prefs.getString(KEY_QUICK_BALL_COLOR_MODE, "PRESET") ?: "PRESET"
    fun setQuickBallColorMode(mode: String) = putString(KEY_QUICK_BALL_COLOR_MODE, mode)

    fun getQuickBallCustomColor(): String = prefs.getString(KEY_QUICK_BALL_CUSTOM_COLOR, "#00E676") ?: "#00E676"
    fun setQuickBallCustomColor(hex: String) = putString(KEY_QUICK_BALL_CUSTOM_COLOR, hex)

    fun getQuickBallBallStyle(): String = prefs.getString(KEY_QUICK_BALL_BALL_STYLE, "CLASSIC") ?: "CLASSIC"
    fun setQuickBallBallStyle(style: String) = putString(KEY_QUICK_BALL_BALL_STYLE, style)

    fun getQuickBallStashDelay(): Long = prefs.getLong(KEY_QUICK_BALL_STASH_DELAY, 2500L)
    fun setQuickBallStashDelay(delayMs: Long) = putLong(KEY_QUICK_BALL_STASH_DELAY, delayMs)

    fun getQuickBallShortcutStyle(): String = prefs.getString(KEY_QUICK_BALL_SHORTCUT_STYLE, "FULL_BLEED") ?: "FULL_BLEED"
    fun setQuickBallShortcutStyle(style: String) = putString(KEY_QUICK_BALL_SHORTCUT_STYLE, style)

    fun getQuickBallIconPack(): String = prefs.getString(KEY_QUICK_BALL_ICON_PACK, "MATERIAL") ?: "MATERIAL"
    fun setQuickBallIconPack(pack: String) = putString(KEY_QUICK_BALL_ICON_PACK, pack)

    fun getQuickBallGestureAction(gestureName: String): Action? {
        val key = "quick_ball_gesture_$gestureName"
        val defaultAction =
            when (gestureName) {
                "DOUBLE_TAP" -> Action.LockScreen
                "TRIPLE_TAP" -> Action.TakeScreenshot
                "LONG_PRESS" -> Action.PowerDialog
                "SWIPE_UP" -> Action.RecentApps
                "SWIPE_DOWN" -> Action.OpenNotifications
                else -> null
            }
        val raw = prefs.getString(key, null) ?: return defaultAction
        if (raw == "NONE") return null
        return ActionGsonAdapter.fromJson(raw) ?: defaultAction
    }

    fun setQuickBallGestureAction(gestureName: String, action: Action?) {
        val key = "quick_ball_gesture_$gestureName"
        val value = if (action == null) "NONE" else ActionGsonAdapter.toJson(action)
        prefs.edit().putString(key, value).apply()
    }

    fun isQuickBallHaptic(): Boolean = getBoolean(KEY_QUICK_BALL_HAPTIC, true)
    fun setQuickBallHaptic(enabled: Boolean) = putBoolean(KEY_QUICK_BALL_HAPTIC, enabled)

    fun getQuickBallPositionY(): Float = getFloat(KEY_QUICK_BALL_POSITION_Y, 0.5f)
    fun setQuickBallPositionY(yRatio: Float) = putFloat(KEY_QUICK_BALL_POSITION_Y, yRatio)

    fun getQuickBallPositionSide(): Int = getInt(KEY_QUICK_BALL_POSITION_SIDE, 0)
    fun setQuickBallPositionSide(side: Int) = putInt(KEY_QUICK_BALL_POSITION_SIDE, side)

    fun getQuickBallSlotAction(slot: Int): Action {
        val key = "quick_ball_slot_$slot"
        val defaultAction =
            when (slot) {
                1 -> Action.Back
                2 -> Action.Home
                3 -> Action.RecentApps
                4 -> Action.TakeScreenshot
                5 -> Action.LockScreen
                6 -> Action.OpenNotifications
                7 -> Action.OpenQuickSettings
                8 -> Action.ToggleFlashlight
                9 -> Action.HapticVibration
                else -> Action.Back
            }
        val raw = prefs.getString(key, null) ?: return defaultAction
        return ActionGsonAdapter.fromJson(raw) ?: defaultAction
    }

    fun setQuickBallSlotAction(slot: Int, action: Action) {
        val key = "quick_ball_slot_$slot"
        prefs.edit().putString(key, ActionGsonAdapter.toJson(action)).apply()
    }

    fun getQuickBallPresetTheme(): String = prefs.getString(KEY_QUICK_BALL_PRESET_THEME, "DEFAULT") ?: "DEFAULT"
    fun setQuickBallPresetTheme(theme: String) = putString(KEY_QUICK_BALL_PRESET_THEME, theme)

    fun getQuickBallConnectorWidth(): Float = getFloat(KEY_QUICK_BALL_CONNECTOR_WIDTH, 2.2f)
    fun setQuickBallConnectorWidth(width: Float) = putFloat(KEY_QUICK_BALL_CONNECTOR_WIDTH, width)

    fun getQuickBallMenuIconSize(): Float = getFloat(KEY_QUICK_BALL_MENU_ICON_SIZE, 24f)
    fun setQuickBallMenuIconSize(size: Float) = putFloat(KEY_QUICK_BALL_MENU_ICON_SIZE, size)

    fun isQuickBallBorderEnabled(): Boolean = getBoolean(KEY_QUICK_BALL_BORDER_ENABLED, false)
    fun setQuickBallBorderEnabled(enabled: Boolean) = putBoolean(KEY_QUICK_BALL_BORDER_ENABLED, enabled)

    fun getQuickBallBorderWidth(): Float = getFloat(KEY_QUICK_BALL_BORDER_WIDTH, 1.5f)
    fun setQuickBallBorderWidth(width: Float) = putFloat(KEY_QUICK_BALL_BORDER_WIDTH, width)

    fun getQuickBallHapticIntensity(): String = prefs.getString(KEY_QUICK_BALL_HAPTIC_INTENSITY, "MEDIUM") ?: "MEDIUM"
    fun setQuickBallHapticIntensity(intensity: String) = putString(KEY_QUICK_BALL_HAPTIC_INTENSITY, intensity)

    fun isQuickBallFlickToSelect(): Boolean = getBoolean(KEY_QUICK_BALL_FLICK_TO_SELECT, true)
    fun setQuickBallFlickToSelect(enabled: Boolean) = putBoolean(KEY_QUICK_BALL_FLICK_TO_SELECT, enabled)

    fun isQuickBallActionHudEnabled(): Boolean = getBoolean(KEY_QUICK_BALL_ACTION_HUD_ENABLED, true)
    fun setQuickBallActionHudEnabled(enabled: Boolean) = putBoolean(KEY_QUICK_BALL_ACTION_HUD_ENABLED, enabled)

    fun getQuickBallActionHudDuration(): Long = getLong(KEY_QUICK_BALL_ACTION_HUD_DURATION, 2000L)
    fun setQuickBallActionHudDuration(duration: Long) = putLong(KEY_QUICK_BALL_ACTION_HUD_DURATION, duration)

    fun getQuickBallHoldToMoveDuration(): Long = getLong(KEY_QUICK_BALL_HOLD_TO_MOVE_DURATION, 400L).coerceIn(200L, 1200L)
    fun setQuickBallHoldToMoveDuration(duration: Long) = putLong(KEY_QUICK_BALL_HOLD_TO_MOVE_DURATION, duration.coerceIn(200L, 1200L))

    fun isQuickBallHoldToMoveEnabled(): Boolean = getBoolean(KEY_QUICK_BALL_HOLD_TO_MOVE_ENABLED, false)
    fun setQuickBallHoldToMoveEnabled(enabled: Boolean) = putBoolean(KEY_QUICK_BALL_HOLD_TO_MOVE_ENABLED, enabled)

    fun getQuickBallPillEdgeOffset(): Float = getFloat(KEY_QUICK_BALL_PILL_EDGE_OFFSET, 0f).coerceIn(0f, 16f)
    fun setQuickBallPillEdgeOffset(offsetDp: Float) = putFloat(KEY_QUICK_BALL_PILL_EDGE_OFFSET, offsetDp.coerceIn(0f, 16f))

    fun getQuickBallLaunchHapticCount(): String = prefs.getString(KEY_QUICK_BALL_LAUNCH_HAPTIC_COUNT, "DOUBLE") ?: "DOUBLE"
    fun setQuickBallLaunchHapticCount(mode: String) = putString(KEY_QUICK_BALL_LAUNCH_HAPTIC_COUNT, mode)

    fun getAppThemeMode(): String = prefs.getString(KEY_APP_THEME_MODE, "SYSTEM") ?: "SYSTEM"
    fun setAppThemeMode(mode: String) = putString(KEY_APP_THEME_MODE, mode)

    fun isAppDynamicColor(): Boolean = getBoolean(KEY_APP_DYNAMIC_COLOR, true)
    fun setAppDynamicColor(enabled: Boolean) = putBoolean(KEY_APP_DYNAMIC_COLOR, enabled)

    fun isAppPitchBlack(): Boolean = getBoolean(KEY_APP_PITCH_BLACK, false)
    fun setAppPitchBlack(enabled: Boolean) = putBoolean(KEY_APP_PITCH_BLACK, enabled)

    fun getQuickBallPillStyle(): String = prefs.getString(KEY_QUICK_BALL_PILL_STYLE, "MIUI_ARC") ?: "MIUI_ARC"
    fun setQuickBallPillStyle(style: String) = putString(KEY_QUICK_BALL_PILL_STYLE, style)

    fun getQuickBallLandscapePositionY(): Float = getFloat(KEY_QUICK_BALL_LANDSCAPE_POSITION_Y, 0.5f)
    fun setQuickBallLandscapePositionY(yRatio: Float) = putFloat(KEY_QUICK_BALL_LANDSCAPE_POSITION_Y, yRatio)

    fun getQuickBallLandscapePositionSide(): Int = getInt(KEY_QUICK_BALL_LANDSCAPE_POSITION_SIDE, 0)
    fun setQuickBallLandscapePositionSide(side: Int) = putInt(KEY_QUICK_BALL_LANDSCAPE_POSITION_SIDE, side)
}
