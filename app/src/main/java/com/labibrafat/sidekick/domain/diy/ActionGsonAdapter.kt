// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.domain.diy

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

object ActionGsonAdapter {
    private const val TYPE_FIELD = "type"
    private const val PACKAGE_NAME_FIELD = "packageName"

    private val objectActionsByName: Map<String, Action> =
        mapOf(
            "HapticVibration" to Action.HapticVibration,
            "Back" to Action.Back,
            "Home" to Action.Home,
            "RecentApps" to Action.RecentApps,
            "OpenNotifications" to Action.OpenNotifications,
            "OpenQuickSettings" to Action.OpenQuickSettings,
            "PowerDialog" to Action.PowerDialog,
            "LockScreen" to Action.LockScreen,
            "TakeScreenshot" to Action.TakeScreenshot,
            "ToggleFlashlight" to Action.ToggleFlashlight,
            "TurnOnFlashlight" to Action.TurnOnFlashlight,
            "TurnOffFlashlight" to Action.TurnOffFlashlight,
            "OpenCamera" to Action.OpenCamera,
            "OpenVideoCamera" to Action.OpenVideoCamera,
            "AIAssistant" to Action.AIAssistant,
            "SplitScreen" to Action.SplitScreen,
            "ToggleMute" to Action.ToggleMute,
            "ToggleDoNotDisturb" to Action.ToggleDoNotDisturb,
            "ToggleVibrate" to Action.ToggleVibrate,
            "ToggleMediaVolume" to Action.ToggleMediaVolume,
            "CycleSoundModes" to Action.CycleSoundModes,
            "MediaPlayPause" to Action.MediaPlayPause,
            "MediaNext" to Action.MediaNext,
            "MediaPrevious" to Action.MediaPrevious,
            "TurnOnAutoBrightness" to Action.TurnOnAutoBrightness,
            "TurnOffAutoBrightness" to Action.TurnOffAutoBrightness,
            "ToggleAutoBrightness" to Action.ToggleAutoBrightness,
        )

    private val nameByObjectAction: Map<Action, String> =
        objectActionsByName.entries.associate { (name, action) -> action to name }

    private fun toJsonObject(action: Action): JsonObject {
        val obj = JsonObject()
        when (action) {
            is Action.OpenApp -> {
                obj.addProperty(TYPE_FIELD, "OpenApp")
                obj.addProperty(PACKAGE_NAME_FIELD, action.packageName)
            }

            else -> {
                val typeName =
                    nameByObjectAction[action]
                        ?: throw IllegalArgumentException("Unknown Action subtype: ${action::class.java.name}")
                obj.addProperty(TYPE_FIELD, typeName)
            }
        }
        return obj
    }

    private fun fromJsonElement(element: JsonElement): Action? {
        if (!element.isJsonObject) return null
        val obj = element.asJsonObject
        val typeElement = obj.get(TYPE_FIELD) ?: return null
        if (!typeElement.isJsonPrimitive || !typeElement.asJsonPrimitive.isString) return null
        val typeName = typeElement.asString
        if (typeName == "OpenApp") {
            val pkgElement = obj.get(PACKAGE_NAME_FIELD)
            val pkg =
                if (pkgElement != null && pkgElement.isJsonPrimitive && pkgElement.asJsonPrimitive.isString) {
                    pkgElement.asString
                } else {
                    ""
                }
            return Action.OpenApp(packageName = pkg)
        }
        return objectActionsByName[typeName]
    }

    fun toJson(action: Action): String = toJsonObject(action).toString()

    fun fromJson(json: String): Action? {
        return try {
            fromJsonElement(JsonParser.parseString(json))
        } catch (_: Exception) {
            null
        }
    }

    fun listToJson(actions: List<Action>): String {
        val array = JsonArray(actions.size)
        for (action in actions) {
            array.add(toJsonObject(action))
        }
        return array.toString()
    }

    fun listFromJson(json: String): List<Action> {
        return try {
            val parsed = JsonParser.parseString(json)
            if (!parsed.isJsonArray) return emptyList()
            val array = parsed.asJsonArray
            buildList(array.size()) {
                for (element in array) {
                    fromJsonElement(element)?.let(::add)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
