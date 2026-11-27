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
    fun testInvalidJsonFallback() {
        val fallback = ActionGsonAdapter.fromJson("invalid json string {}")
        assertNull(fallback)
    }
}