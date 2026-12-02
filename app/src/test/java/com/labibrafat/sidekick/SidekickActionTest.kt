package com.labibrafat.sidekick

import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.domain.diy.ActionGsonAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SidekickActionTest {

    @Test
    fun testSystemActionSerialization() {
        val home = Action.Home
        val json = ActionGsonAdapter.toJson(home)
        val deserialized = ActionGsonAdapter.fromJson(json)

        assertEquals(Action.Home, deserialized)
    }

    @Test
    fun testAppActionSerialization() {
        val openApp = Action.OpenApp("com.whatsapp")
        val json = ActionGsonAdapter.toJson(openApp)
        val deserialized = ActionGsonAdapter.fromJson(json)

        assertTrue(deserialized is Action.OpenApp)
        val app = deserialized as Action.OpenApp
        assertEquals("com.whatsapp", app.packageName)
    }

    @Test
    fun testImplementedActionsListSerialization() {
        val actions = listOf(
            Action.Back,
            Action.SplitScreen,
            Action.ToggleDoNotDisturb,
            Action.ToggleMediaVolume,
            Action.CycleSoundModes,
            Action.ToggleAutoBrightness,
            Action.OpenApp("com.whatsapp"),
        )
        val json = ActionGsonAdapter.listToJson(actions)
        val restored = ActionGsonAdapter.listFromJson(json)
        assertEquals(actions, restored)
    }

    @Test
    fun testInvalidJsonFallback() {
        val fallback = ActionGsonAdapter.fromJson("invalid json string {}")
        assertNull(fallback)
    }

    @Test
    fun testAllActionSubtypesRoundTrip() {
        val allActions = listOf(
            Action.HapticVibration,
            Action.Back,
            Action.Home,
            Action.RecentApps,
            Action.OpenNotifications,
            Action.OpenQuickSettings,
            Action.PowerDialog,
            Action.LockScreen,
            Action.TakeScreenshot,
            Action.ToggleFlashlight,
            Action.TurnOnFlashlight,
            Action.TurnOffFlashlight,
            Action.OpenCamera,
            Action.OpenVideoCamera,
            Action.AIAssistant,
            Action.SplitScreen,
            Action.ToggleMute,
            Action.ToggleDoNotDisturb,
            Action.ToggleVibrate,
            Action.ToggleMediaVolume,
            Action.CycleSoundModes,
            Action.MediaPlayPause,
            Action.MediaNext,
            Action.MediaPrevious,
            Action.TurnOnAutoBrightness,
            Action.TurnOffAutoBrightness,
            Action.ToggleAutoBrightness,
            Action.OpenApp("org.example.sidekick.test"),
            Action.OpenApp(""),
        )

        for (action in allActions) {
            val encoded = ActionGsonAdapter.toJson(action)
            val decoded = ActionGsonAdapter.fromJson(encoded)
            assertEquals("Failed round-trip for $action ($encoded)", action, decoded)
        }

        val encodedList = ActionGsonAdapter.listToJson(allActions)
        val decodedList = ActionGsonAdapter.listFromJson(encodedList)
        assertEquals(allActions, decodedList)
    }

    @Test
    fun testMalformedPayloadsDoNotThrow() {
        assertNull(ActionGsonAdapter.fromJson("""{"type":"NonExistentAction"}"""))
        assertNull(ActionGsonAdapter.fromJson("""{"type":123}"""))
        assertNull(ActionGsonAdapter.fromJson("""{"packageName":"com.foo"}"""))
        assertNull(ActionGsonAdapter.fromJson("[]"))
        assertEquals(
            Action.OpenApp(""),
            ActionGsonAdapter.fromJson("""{"type":"OpenApp","packageName":999}"""),
        )
        assertEquals(emptyList<Action>(), ActionGsonAdapter.listFromJson("""{"not":"an array"}"""))
    }
}