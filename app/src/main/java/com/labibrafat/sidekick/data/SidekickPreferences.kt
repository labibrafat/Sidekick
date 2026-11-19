package com.labibrafat.sidekick.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SidekickPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sidekick_prefs", Context.MODE_PRIVATE)

    private val _enabledFlow = MutableStateFlow(isEnabled())
    val enabledFlow: StateFlow<Boolean> = _enabledFlow.asStateFlow()

    private val _slotsFlow = MutableStateFlow(getSlotActions())
    val slotsFlow: StateFlow<List<SidekickAction>> = _slotsFlow.asStateFlow()

    fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)
    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _enabledFlow.value = enabled
    }

    fun getSlotCount(): Int = prefs.getInt(KEY_SLOT_COUNT, 5).coerceIn(3, 9)
    fun setSlotCount(count: Int) {
        prefs.edit().putInt(KEY_SLOT_COUNT, count.coerceIn(3, 9)).apply()
        _slotsFlow.value = getSlotActions()
    }

    fun getSlotActions(): List<SidekickAction> {
        val count = getSlotCount()
        return (1..count).map { slot ->
            val json = prefs.getString("${KEY_SLOT_PREFIX}$slot", null)
            if (json != null) {
                SidekickAction.fromJson(json)
            } else {
                SidekickAction.defaultActions.getOrElse(slot - 1) { SidekickAction.Home }
            }
        }
    }

    fun setSlotActions(actions: List<SidekickAction>) {
        val editor = prefs.edit()
        editor.putInt(KEY_SLOT_COUNT, actions.size.coerceIn(3, 9))
        actions.forEachIndexed { index, action ->
            editor.putString("${KEY_SLOT_PREFIX}${index + 1}", action.toJson())
        }
        editor.apply()
        _slotsFlow.value = actions
    }

    fun setSlotAction(slot: Int, action: SidekickAction) {
        prefs.edit().putString("${KEY_SLOT_PREFIX}$slot", action.toJson()).apply()
        _slotsFlow.value = getSlotActions()
    }

    // Pill Style
    fun getPillStyle(): String = prefs.getString(KEY_PILL_STYLE, "MIUI_ARC") ?: "MIUI_ARC"
    fun setPillStyle(style: String) = prefs.edit().putString(KEY_PILL_STYLE, style).apply()

    // Gestures
    fun isFlickToSelect(): Boolean = prefs.getBoolean(KEY_FLICK_TO_SELECT, true)
    fun setFlickToSelect(enabled: Boolean) = prefs.edit().putBoolean(KEY_FLICK_TO_SELECT, enabled).apply()

    fun getHoldToMoveDuration(): Long = prefs.getLong(KEY_HOLD_TO_MOVE_MS, 1500L).coerceIn(1000L, 5000L)
    fun setHoldToMoveDuration(ms: Long) = prefs.edit().putLong(KEY_HOLD_TO_MOVE_MS, ms.coerceIn(1000L, 5000L)).apply()

    fun isStickToEdge(): Boolean = prefs.getBoolean(KEY_STICK_TO_EDGE, true)
    fun setStickToEdge(enabled: Boolean) = prefs.edit().putBoolean(KEY_STICK_TO_EDGE, enabled).apply()

    fun getStashDelay(): Long = prefs.getLong(KEY_STASH_DELAY_MS, 3000L)
    fun setStashDelay(ms: Long) = prefs.edit().putLong(KEY_STASH_DELAY_MS, ms).apply()

    fun isHaptic(): Boolean = prefs.getBoolean(KEY_HAPTIC, true)
    fun setHaptic(enabled: Boolean) = prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()

    // Sizing
    fun getBallSize(): Float = prefs.getFloat(KEY_BALL_SIZE, 52f)
    fun setBallSize(size: Float) = prefs.edit().putFloat(KEY_BALL_SIZE, size).apply()

    fun getMenuRadius(): Float = prefs.getFloat(KEY_MENU_RADIUS, 120f)
    fun setMenuRadius(radius: Float) = prefs.edit().putFloat(KEY_MENU_RADIUS, radius).apply()

    fun getMenuButtonSize(): Float = prefs.getFloat(KEY_MENU_BUTTON_SIZE, 48f)
    fun setMenuButtonSize(size: Float) = prefs.edit().putFloat(KEY_MENU_BUTTON_SIZE, size).apply()

    fun getMenuIconSize(): Float = prefs.getFloat(KEY_MENU_ICON_SIZE, 26f)
    fun setMenuIconSize(size: Float) = prefs.edit().putFloat(KEY_MENU_ICON_SIZE, size).apply()

    fun getPillThickness(): Float = prefs.getFloat(KEY_PILL_THICKNESS, 4.5f)
    fun setPillThickness(thickness: Float) = prefs.edit().putFloat(KEY_PILL_THICKNESS, thickness).apply()

    fun getPillHeight(): Float = prefs.getFloat(KEY_PILL_HEIGHT, 84f)
    fun setPillHeight(height: Float) = prefs.edit().putFloat(KEY_PILL_HEIGHT, height).apply()

    fun getPillTouchWidth(): Float = prefs.getFloat(KEY_PILL_TOUCH_WIDTH, 26f)
    fun setPillTouchWidth(width: Float) = prefs.edit().putFloat(KEY_PILL_TOUCH_WIDTH, width).apply()

    fun getIdleAlpha(): Float = prefs.getFloat(KEY_IDLE_ALPHA, 0.45f)
    fun setIdleAlpha(alpha: Float) = prefs.edit().putFloat(KEY_IDLE_ALPHA, alpha).apply()

    // Theming
    fun getThemeMode(): String = prefs.getString(KEY_THEME_MODE, "DYNAMIC") ?: "DYNAMIC"
    fun setThemeMode(mode: String) = prefs.edit().putString(KEY_THEME_MODE, mode).apply()

    fun getPresetTheme(): String = prefs.getString(KEY_PRESET_THEME, "Default") ?: "Default"
    fun setPresetTheme(theme: String) = prefs.edit().putString(KEY_PRESET_THEME, theme).apply()

    fun getCustomColor(): Int = prefs.getInt(KEY_CUSTOM_COLOR, 0xFF3F51B5.toInt())
    fun setCustomColor(color: Int) = prefs.edit().putInt(KEY_CUSTOM_COLOR, color).apply()

    fun getBallStyle(): String = prefs.getString(KEY_BALL_STYLE, "CLASSIC") ?: "CLASSIC"
    fun setBallStyle(style: String) = prefs.edit().putString(KEY_BALL_STYLE, style).apply()

    fun getConnectorStyle(): String = prefs.getString(KEY_CONNECTOR_STYLE, "SOLID_LINE") ?: "SOLID_LINE"
    fun setConnectorStyle(style: String) = prefs.edit().putString(KEY_CONNECTOR_STYLE, style).apply()

    fun getConnectorWidth(): Float = prefs.getFloat(KEY_CONNECTOR_WIDTH, 2.5f)
    fun setConnectorWidth(width: Float) = prefs.edit().putFloat(KEY_CONNECTOR_WIDTH, width).apply()

    fun isBorderEnabled(): Boolean = prefs.getBoolean(KEY_BORDER_ENABLED, false)
    fun setBorderEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_BORDER_ENABLED, enabled).apply()

    // Gestures
    fun getGestureAction(gestureName: String): SidekickAction? {
        val json = prefs.getString("${KEY_GESTURE_PREFIX}$gestureName", null) ?: return null
        return SidekickAction.fromJson(json)
    }

    fun setGestureAction(gestureName: String, action: SidekickAction) {
        prefs.edit().putString("${KEY_GESTURE_PREFIX}$gestureName", action.toJson()).apply()
    }

    // Position
    fun getPositionSide(): Int = prefs.getInt(KEY_POSITION_SIDE, 0) // 0 = right, 1 = left
    fun setPositionSide(side: Int) = prefs.edit().putInt(KEY_POSITION_SIDE, side).apply()

    fun getPositionYRatio(): Float = prefs.getFloat(KEY_POSITION_Y_RATIO, 0.5f)
    fun setPositionYRatio(ratio: Float) = prefs.edit().putFloat(KEY_POSITION_Y_RATIO, ratio).apply()

    companion object {
        private const val KEY_ENABLED = "sidekick_enabled"
        private const val KEY_SLOT_COUNT = "sidekick_slot_count"
        private const val KEY_SLOT_PREFIX = "sidekick_slot_"
        private const val KEY_PILL_STYLE = "sidekick_pill_style"
        private const val KEY_FLICK_TO_SELECT = "sidekick_flick_to_select"
        private const val KEY_HOLD_TO_MOVE_MS = "sidekick_hold_to_move_ms"
        private const val KEY_STICK_TO_EDGE = "sidekick_stick_to_edge"
        private const val KEY_STASH_DELAY_MS = "sidekick_stash_delay_ms"
        private const val KEY_HAPTIC = "sidekick_haptic"

        private const val KEY_BALL_SIZE = "sidekick_ball_size"
        private const val KEY_MENU_RADIUS = "sidekick_menu_radius"
        private const val KEY_MENU_BUTTON_SIZE = "sidekick_menu_button_size"
        private const val KEY_MENU_ICON_SIZE = "sidekick_menu_icon_size"
        private const val KEY_PILL_THICKNESS = "sidekick_pill_thickness"
        private const val KEY_PILL_HEIGHT = "sidekick_pill_height"
        private const val KEY_PILL_TOUCH_WIDTH = "sidekick_pill_touch_width"
        private const val KEY_IDLE_ALPHA = "sidekick_idle_alpha"

        private const val KEY_THEME_MODE = "sidekick_theme_mode"
        private const val KEY_PRESET_THEME = "sidekick_preset_theme"
        private const val KEY_CUSTOM_COLOR = "sidekick_custom_color"
        private const val KEY_BALL_STYLE = "sidekick_ball_style"
        private const val KEY_CONNECTOR_STYLE = "sidekick_connector_style"
        private const val KEY_CONNECTOR_WIDTH = "sidekick_connector_width"
        private const val KEY_BORDER_ENABLED = "sidekick_border_enabled"

        private const val KEY_GESTURE_PREFIX = "sidekick_gesture_"
        private const val KEY_POSITION_SIDE = "sidekick_position_side"
        private const val KEY_POSITION_Y_RATIO = "sidekick_position_y_ratio"
    }
}
