package com.labibrafat.sidekick

import com.labibrafat.sidekick.data.SidekickAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SidekickActionTest {

    @Test
    fun testSystemActionSerialization() {
        val home = SidekickAction.Home
        val json = home.toJson()
        val deserialized = SidekickAction.fromJson(json)

        assertEquals(SidekickAction.Home, deserialized)
        assertEquals("Home", deserialized.title)
    }

    @Test
    fun testAppActionSerialization() {
        val openApp = SidekickAction.OpenApp("com.whatsapp", "WhatsApp")
        val json = openApp.toJson()
        val deserialized = SidekickAction.fromJson(json)

        assertTrue(deserialized is SidekickAction.OpenApp)
        val app = deserialized as SidekickAction.OpenApp
        assertEquals("com.whatsapp", app.packageName)
        assertEquals("WhatsApp", app.appLabel)
    }

    @Test
    fun testDefaultActionsCount() {
        val defaults = SidekickAction.defaultActions
        assertEquals(5, defaults.size)
    }

    @Test
    fun testInvalidJsonFallback() {
        val fallback = SidekickAction.fromJson("invalid json string {}")
        assertEquals(SidekickAction.None, fallback)
    }
}
