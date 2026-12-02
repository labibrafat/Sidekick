package com.labibrafat.sidekick.ui.features.system.quickball

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action

@Keep
enum class QuickBallIconPack(@field:StringRes val titleRes: Int) {
    MATERIAL(R.string.quick_ball_icon_pack_material),
    CLASSIC(R.string.quick_ball_icon_pack_classic),
    FILLED(R.string.quick_ball_icon_pack_filled),
    DUOTONE(R.string.quick_ball_icon_pack_duotone),
    SHARP_TECH(R.string.quick_ball_icon_pack_sharp_tech);

    companion object {
        fun fromName(name: String?): QuickBallIconPack =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MATERIAL
    }
}

object QuickBallIconResolver {
    private enum class IconKey {
        BACK, HOME, RECENT, NOTIFICATION, QUICK_SETTINGS, POWER_MENU, LOCK, SCREENSHOT,
        TORCH, TORCH_ON, TORCH_OFF, CAMERA, VIDEO_CAMERA, AI_ASSISTANT, SPLIT_SCREEN,
        SILENT, DND, VIBRATE, VOLUME_PANEL, VOLUME_UP, PLAY_PAUSE, NEXT_TRACK,
        PREVIOUS_TRACK, BRIGHTNESS_UP, BRIGHTNESS_DOWN, BRIGHTNESS_AUTO,
    }

    private class PackSet(
        @DrawableRes val classic: Int,
        @DrawableRes val filled: Int,
        @DrawableRes val duotone: Int,
        @DrawableRes val sharp: Int,
    )

    private val table: Map<IconKey, PackSet> = mapOf(
        IconKey.BACK to PackSet(R.drawable.qb_classic_back, R.drawable.qb_filled_back, R.drawable.qb_duotone_back, R.drawable.qb_sharp_back),
        IconKey.HOME to PackSet(R.drawable.qb_classic_home, R.drawable.qb_filled_home, R.drawable.qb_duotone_home, R.drawable.qb_sharp_home),
        IconKey.RECENT to PackSet(R.drawable.qb_classic_recent, R.drawable.qb_filled_recent, R.drawable.qb_duotone_recent, R.drawable.qb_sharp_recent),
        IconKey.NOTIFICATION to PackSet(R.drawable.qb_classic_notification, R.drawable.qb_filled_notification, R.drawable.qb_duotone_notification, R.drawable.qb_sharp_notification),
        IconKey.QUICK_SETTINGS to PackSet(R.drawable.qb_classic_quick_settings, R.drawable.qb_filled_quick_settings, R.drawable.qb_duotone_quick_settings, R.drawable.qb_sharp_quick_settings),
        IconKey.POWER_MENU to PackSet(R.drawable.qb_classic_power_menu, R.drawable.qb_filled_power_menu, R.drawable.qb_duotone_power_menu, R.drawable.qb_sharp_power_menu),
        IconKey.LOCK to PackSet(R.drawable.qb_classic_lock, R.drawable.qb_filled_lock, R.drawable.qb_duotone_lock, R.drawable.qb_sharp_lock),
        IconKey.SCREENSHOT to PackSet(R.drawable.qb_classic_screenshot, R.drawable.qb_filled_screenshot, R.drawable.qb_duotone_screenshot, R.drawable.qb_sharp_screenshot),
        IconKey.TORCH to PackSet(R.drawable.qb_classic_torch, R.drawable.qb_filled_torch, R.drawable.qb_duotone_torch, R.drawable.qb_sharp_torch),
        IconKey.TORCH_ON to PackSet(R.drawable.qb_classic_torch_on, R.drawable.qb_filled_torch_on, R.drawable.qb_duotone_torch_on, R.drawable.qb_sharp_torch_on),
        IconKey.TORCH_OFF to PackSet(R.drawable.qb_classic_torch_off, R.drawable.qb_filled_torch_off, R.drawable.qb_duotone_torch_off, R.drawable.qb_sharp_torch_off),
        IconKey.CAMERA to PackSet(R.drawable.qb_classic_camera, R.drawable.qb_filled_camera, R.drawable.qb_duotone_camera, R.drawable.qb_sharp_camera),
        IconKey.VIDEO_CAMERA to PackSet(R.drawable.qb_classic_video_camera, R.drawable.qb_filled_video_camera, R.drawable.qb_duotone_video_camera, R.drawable.qb_sharp_video_camera),
        IconKey.AI_ASSISTANT to PackSet(R.drawable.qb_classic_ai_assistant, R.drawable.qb_filled_ai_assistant, R.drawable.qb_duotone_ai_assistant, R.drawable.qb_sharp_ai_assistant),
        IconKey.SPLIT_SCREEN to PackSet(R.drawable.qb_classic_split_screen, R.drawable.qb_filled_split_screen, R.drawable.qb_duotone_split_screen, R.drawable.qb_sharp_split_screen),
        IconKey.SILENT to PackSet(R.drawable.qb_classic_silent, R.drawable.qb_filled_silent, R.drawable.qb_duotone_silent, R.drawable.qb_sharp_silent),
        IconKey.DND to PackSet(R.drawable.qb_classic_dnd, R.drawable.qb_filled_dnd, R.drawable.qb_duotone_dnd, R.drawable.qb_sharp_dnd),
        IconKey.VIBRATE to PackSet(R.drawable.qb_classic_vibrate, R.drawable.qb_filled_vibrate, R.drawable.qb_duotone_vibrate, R.drawable.qb_sharp_vibrate),
        IconKey.VOLUME_PANEL to PackSet(R.drawable.qb_classic_volume_panel, R.drawable.qb_filled_volume_panel, R.drawable.qb_duotone_volume_panel, R.drawable.qb_sharp_volume_panel),
        IconKey.VOLUME_UP to PackSet(R.drawable.qb_classic_volume_up, R.drawable.qb_filled_volume_up, R.drawable.qb_duotone_volume_up, R.drawable.qb_sharp_volume_up),
        IconKey.PLAY_PAUSE to PackSet(R.drawable.qb_classic_play_pause, R.drawable.qb_filled_play_pause, R.drawable.qb_duotone_play_pause, R.drawable.qb_sharp_play_pause),
        IconKey.NEXT_TRACK to PackSet(R.drawable.qb_classic_next_track, R.drawable.qb_filled_next_track, R.drawable.qb_duotone_next_track, R.drawable.qb_sharp_next_track),
        IconKey.PREVIOUS_TRACK to PackSet(R.drawable.qb_classic_previous_track, R.drawable.qb_filled_previous_track, R.drawable.qb_duotone_previous_track, R.drawable.qb_sharp_previous_track),
        IconKey.BRIGHTNESS_UP to PackSet(R.drawable.qb_classic_brightness_up, R.drawable.qb_filled_brightness_up, R.drawable.qb_duotone_brightness_up, R.drawable.qb_sharp_brightness_up),
        IconKey.BRIGHTNESS_DOWN to PackSet(R.drawable.qb_classic_brightness_down, R.drawable.qb_filled_brightness_down, R.drawable.qb_duotone_brightness_down, R.drawable.qb_sharp_brightness_down),
        IconKey.BRIGHTNESS_AUTO to PackSet(R.drawable.qb_classic_brightness_up, R.drawable.qb_filled_brightness_auto, R.drawable.qb_duotone_brightness_auto, R.drawable.qb_sharp_brightness_auto),
    )

    private fun keyFor(action: Action): IconKey? = when (action) {
        is Action.Back -> IconKey.BACK
        is Action.Home -> IconKey.HOME
        is Action.RecentApps -> IconKey.RECENT
        is Action.OpenNotifications -> IconKey.NOTIFICATION
        is Action.OpenQuickSettings -> IconKey.QUICK_SETTINGS
        is Action.PowerDialog -> IconKey.POWER_MENU
        is Action.LockScreen -> IconKey.LOCK
        is Action.TakeScreenshot -> IconKey.SCREENSHOT
        is Action.ToggleFlashlight -> IconKey.TORCH
        is Action.TurnOnFlashlight -> IconKey.TORCH_ON
        is Action.TurnOffFlashlight -> IconKey.TORCH_OFF
        is Action.OpenCamera -> IconKey.CAMERA
        is Action.OpenVideoCamera -> IconKey.VIDEO_CAMERA
        is Action.AIAssistant -> IconKey.AI_ASSISTANT
        is Action.SplitScreen -> IconKey.SPLIT_SCREEN
        is Action.ToggleMute -> IconKey.SILENT
        is Action.ToggleDoNotDisturb -> IconKey.DND
        is Action.HapticVibration, is Action.ToggleVibrate -> IconKey.VIBRATE
        is Action.ToggleMediaVolume -> IconKey.VOLUME_PANEL
        is Action.CycleSoundModes -> IconKey.VOLUME_UP
        is Action.MediaPlayPause -> IconKey.PLAY_PAUSE
        is Action.MediaNext -> IconKey.NEXT_TRACK
        is Action.MediaPrevious -> IconKey.PREVIOUS_TRACK
        is Action.TurnOnAutoBrightness -> IconKey.BRIGHTNESS_UP
        is Action.TurnOffAutoBrightness -> IconKey.BRIGHTNESS_DOWN
        is Action.ToggleAutoBrightness -> IconKey.BRIGHTNESS_AUTO
        is Action.OpenApp -> null
    }

    fun resolveIcon(action: Action, iconPack: QuickBallIconPack): Int {
        if (iconPack == QuickBallIconPack.MATERIAL) return action.icon
        val packSet = keyFor(action)?.let { table[it] } ?: return action.icon
        return when (iconPack) {
            QuickBallIconPack.MATERIAL -> action.icon
            QuickBallIconPack.CLASSIC -> packSet.classic
            QuickBallIconPack.FILLED -> packSet.filled
            QuickBallIconPack.DUOTONE -> packSet.duotone
            QuickBallIconPack.SHARP_TECH -> packSet.sharp
        }
    }
}
