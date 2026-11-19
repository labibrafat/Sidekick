package com.labibrafat.sidekick.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.labibrafat.sidekick.R

sealed class SidekickAction(
    val id: String,
    val title: String,
    val iconRes: Int,
) {
    object Home : SidekickAction("home", "Home", R.drawable.qb_classic_home)
    object Back : SidekickAction("back", "Back", R.drawable.qb_classic_back)
    object RecentApps : SidekickAction("recents", "Recent Apps", R.drawable.qb_classic_recent)
    object Notifications : SidekickAction("notifications", "Notifications", R.drawable.qb_classic_notification)
    object QuickSettings : SidekickAction("quick_settings", "Quick Settings", R.drawable.qb_classic_quick_settings)
    object LockScreen : SidekickAction("lock_screen", "Lock Screen", R.drawable.qb_classic_lock)
    object PowerDialog : SidekickAction("power_menu", "Power Menu", R.drawable.qb_classic_power_menu)
    object ToggleFlashlight : SidekickAction("flashlight", "Flashlight", R.drawable.qb_classic_torch)
    object TakeScreenshot : SidekickAction("screenshot", "Screenshot", R.drawable.qb_classic_screenshot)
    object SplitScreen : SidekickAction("split_screen", "Split Screen", R.drawable.qb_classic_recent)
    object VolumePanel : SidekickAction("volume_panel", "Volume Panel", R.drawable.qb_classic_volume_panel)
    object None : SidekickAction("none", "None", R.drawable.qb_classic_home)

    data class OpenApp(
        val packageName: String,
        val appLabel: String,
    ) : SidekickAction("app:$packageName", appLabel, R.drawable.qb_classic_home)

    fun toJson(): String {
        val obj = JsonObject()
        obj.addProperty("type", when (this) {
            is OpenApp -> "app"
            else -> id
        })
        if (this is OpenApp) {
            obj.addProperty("package", packageName)
            obj.addProperty("label", appLabel)
        }
        return obj.toString()
    }

    companion object {
        private val gson = Gson()

        val defaultActions = listOf(
            Back,
            Home,
            RecentApps,
            ToggleFlashlight,
            TakeScreenshot,
        )

        fun allSystemActions(): List<SidekickAction> = listOf(
            Back,
            Home,
            RecentApps,
            Notifications,
            QuickSettings,
            ToggleFlashlight,
            TakeScreenshot,
            LockScreen,
            PowerDialog,
            VolumePanel,
            SplitScreen,
        )

        fun fromJson(json: String?): SidekickAction {
            if (json.isNullOrBlank()) return None
            return try {
                val obj = gson.fromJson(json, JsonObject::class.java)
                val type = obj.get("type")?.asString ?: return None
                when (type) {
                    "home" -> Home
                    "back" -> Back
                    "recents" -> RecentApps
                    "notifications" -> Notifications
                    "quick_settings" -> QuickSettings
                    "lock_screen" -> LockScreen
                    "power_menu" -> PowerDialog
                    "flashlight" -> ToggleFlashlight
                    "screenshot" -> TakeScreenshot
                    "split_screen" -> SplitScreen
                    "volume_panel" -> VolumePanel
                    "app" -> {
                        val pkg = obj.get("package")?.asString ?: ""
                        val label = obj.get("label")?.asString ?: pkg
                        OpenApp(pkg, label)
                    }
                    else -> None
                }
            } catch (_: Exception) {
                None
            }
        }
    }
}
