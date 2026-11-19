/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Domain Layer Models & Registries
 * File: Action.kt
 * Description: Domain model for Quick Ball system actions and shortcuts.
 */

package com.labibrafat.sidekick.domain.diy

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.google.gson.annotations.SerializedName
import com.labibrafat.sidekick.R

@Keep
sealed interface Action {
    @get:StringRes
    val title: Int

    @get:DrawableRes
    val icon: Int
    val permissions: List<String>
        get() = emptyList()
    val isConfigurable: Boolean
        get() = false

    @Keep
    data object HapticVibration : Action {
        override val title: Int = R.string.diy_action_haptic
        override val icon: Int = R.drawable.rounded_mobile_vibrate_24
    }

    @Keep
    data object Back : Action {
        override val title: Int = R.string.diy_action_back
        override val icon: Int = R.drawable.rounded_arrow_back_24
    }

    @Keep
    data object Home : Action {
        override val title: Int = R.string.diy_action_home
        override val icon: Int = R.drawable.rounded_home_24
    }

    @Keep
    data object RecentApps : Action {
        override val title: Int = R.string.diy_action_recents
        override val icon: Int = R.drawable.rounded_grid_view_24
    }

    @Keep
    data object OpenNotifications : Action {
        override val title: Int = R.string.diy_action_notifications
        override val icon: Int = R.drawable.rounded_notifications_24
    }

    @Keep
    data object OpenQuickSettings : Action {
        override val title: Int = R.string.diy_action_quick_settings
        override val icon: Int = R.drawable.rounded_notification_settings_24
    }

    @Keep
    data object PowerDialog : Action {
        override val title: Int = R.string.diy_action_power_dialog
        override val icon: Int = R.drawable.rounded_power_settings_new_24
    }

    @Keep
    data object LockScreen : Action {
        override val title: Int = R.string.diy_action_lock_screen
        override val icon: Int = R.drawable.rounded_lock_24
    }

    @Keep
    data object TakeScreenshot : Action {
        override val title: Int = R.string.diy_action_screenshot
        override val icon: Int = R.drawable.qb_classic_screenshot
    }

    @Keep
    data object ToggleFlashlight : Action {
        override val title: Int = R.string.diy_action_toggle_flashlight
        override val icon: Int = R.drawable.qb_classic_torch
        override val permissions: List<String> = listOf("CAMERA")
    }

    @Keep
    data object TurnOnFlashlight : Action {
        override val title: Int = R.string.diy_action_turn_on_flashlight
        override val icon: Int = R.drawable.qb_classic_torch
        override val permissions: List<String> = listOf("CAMERA")
    }

    @Keep
    data object TurnOffFlashlight : Action {
        override val title: Int = R.string.diy_action_turn_off_flashlight
        override val icon: Int = R.drawable.qb_classic_torch
        override val permissions: List<String> = listOf("CAMERA")
    }

    @Keep
    data class OpenApp(
        @SerializedName("packageName") val packageName: String = "",
    ) : Action {
        override val title: Int get() = R.string.diy_action_open_app
        override val icon: Int get() = R.drawable.rounded_apps_24
        override val isConfigurable: Boolean get() = true
    }

    @Keep
    data object OpenCamera : Action {
        override val title: Int = R.string.diy_action_open_camera
        override val icon: Int = R.drawable.rounded_photo_camera_24
    }

    @Keep
    data object OpenVideoCamera : Action {
        override val title: Int = R.string.diy_action_open_video_camera
        override val icon: Int = R.drawable.rounded_videocam_24
    }

    @Keep
    data object OpenQrScanner : Action {
        override val title: Int = R.string.diy_action_open_qr_scanner
        override val icon: Int = R.drawable.rounded_search_24
    }

    @Keep
    data object AIAssistant : Action {
        override val title: Int = R.string.diy_action_ai_assistant
        override val icon: Int = R.drawable.rounded_search_24
    }

    @Keep
    data object SplitScreen : Action {
        override val title: Int = R.string.diy_action_split_screen
        override val icon: Int = R.drawable.rounded_grid_view_24
    }

    @Keep
    data object ToggleMute : Action {
        override val title: Int = R.string.diy_action_toggle_mute
        override val icon: Int = R.drawable.rounded_volume_off_24
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object ToggleDoNotDisturb : Action {
        override val title: Int = R.string.diy_action_toggle_dnd
        override val icon: Int = R.drawable.rounded_do_not_disturb_on_24
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object ToggleVibrate : Action {
        override val title: Int = R.string.diy_action_toggle_vibrate
        override val icon: Int = R.drawable.qb_classic_vibrate
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object ToggleMediaVolume : Action {
        override val title: Int = R.string.diy_action_toggle_media_volume
        override val icon: Int = R.drawable.rounded_volume_up_24
    }

    @Keep
    data object CycleSoundModes : Action {
        override val title: Int = R.string.diy_action_cycle_sound_modes
        override val icon: Int = R.drawable.qb_classic_volume_up
        override val permissions: List<String> = listOf("NOTIFICATION_POLICY")
    }

    @Keep
    data object MediaPlayPause : Action {
        override val title: Int = R.string.diy_action_media_play_pause
        override val icon: Int = R.drawable.rounded_play_arrow_24
    }

    @Keep
    data object MediaNext : Action {
        override val title: Int = R.string.diy_action_media_next
        override val icon: Int = R.drawable.rounded_skip_next_24
    }

    @Keep
    data object MediaPrevious : Action {
        override val title: Int = R.string.diy_action_media_previous
        override val icon: Int = R.drawable.rounded_skip_previous_24
    }

    @Keep
    data object TurnOnWifi : Action {
        override val title: Int = R.string.diy_action_turn_on_wifi
        override val icon: Int = R.drawable.qb_classic_wifi
    }

    @Keep
    data object TurnOffWifi : Action {
        override val title: Int = R.string.diy_action_turn_off_wifi
        override val icon: Int = R.drawable.qb_classic_wifi
    }

    @Keep
    data object ToggleWifi : Action {
        override val title: Int = R.string.diy_action_toggle_wifi
        override val icon: Int = R.drawable.qb_classic_wifi
    }

    @Keep
    data object TurnOnCellularData : Action {
        override val title: Int = R.string.diy_action_turn_on_cellular
        override val icon: Int = R.drawable.qb_classic_mobile_data
    }

    @Keep
    data object TurnOffCellularData : Action {
        override val title: Int = R.string.diy_action_turn_off_cellular
        override val icon: Int = R.drawable.qb_classic_mobile_data
    }

    @Keep
    data object ToggleCellularData : Action {
        override val title: Int = R.string.diy_action_toggle_cellular
        override val icon: Int = R.drawable.qb_classic_mobile_data
    }

    @Keep
    data object TurnOnHotspot : Action {
        override val title: Int = R.string.diy_action_turn_on_hotspot
        override val icon: Int = R.drawable.qb_classic_wifi
    }

    @Keep
    data object TurnOffHotspot : Action {
        override val title: Int = R.string.diy_action_turn_off_hotspot
        override val icon: Int = R.drawable.qb_classic_wifi
    }

    @Keep
    data object ToggleHotspot : Action {
        override val title: Int = R.string.diy_action_toggle_hotspot
        override val icon: Int = R.drawable.qb_classic_wifi
    }

    @Keep
    data object TurnOnAutoBrightness : Action {
        override val title: Int = R.string.diy_action_turn_on_auto_brightness
        override val icon: Int = R.drawable.qb_classic_brightness_up
        override val permissions: List<String> = listOf("WRITE_SETTINGS")
    }

    @Keep
    data object TurnOffAutoBrightness : Action {
        override val title: Int = R.string.diy_action_turn_off_auto_brightness
        override val icon: Int = R.drawable.qb_classic_brightness_down
        override val permissions: List<String> = listOf("WRITE_SETTINGS")
    }

    @Keep
    data object ToggleAutoBrightness : Action {
        override val title: Int = R.string.diy_action_toggle_auto_brightness
        override val icon: Int = R.drawable.qb_classic_brightness_up
        override val permissions: List<String> = listOf("WRITE_SETTINGS")
    }
}
