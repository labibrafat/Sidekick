package com.labibrafat.sidekick

import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconPack
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallIconPackTest {

    private val allSystemActions: List<Action> = listOf(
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
    )

    @Test
    fun testEverySystemActionResolvesDistinctResourcePerNonMaterialPack() {
        assertEquals(5, QuickBallIconPack.entries.size)

        for (action in allSystemActions) {
            val classic = QuickBallIconResolver.resolveIcon(action, QuickBallIconPack.CLASSIC)
            val filled = QuickBallIconResolver.resolveIcon(action, QuickBallIconPack.FILLED)
            val duotone = QuickBallIconResolver.resolveIcon(action, QuickBallIconPack.DUOTONE)
            val sharp = QuickBallIconResolver.resolveIcon(action, QuickBallIconPack.SHARP_TECH)

            assertTrue("Action $action has 0 icon resource", classic != 0 && filled != 0 && duotone != 0 && sharp != 0)
            assertNotEquals("Classic == Filled for $action", classic, filled)
            assertNotEquals("Filled == Duotone for $action", filled, duotone)
            assertNotEquals("Duotone == Sharp for $action", duotone, sharp)
            assertNotEquals("Classic == Sharp for $action", classic, sharp)
            assertNotEquals("Classic == Duotone for $action", classic, duotone)
            assertNotEquals("Filled == Sharp for $action", filled, sharp)
        }
    }

    @Test
    fun testOpenAppFallsBackGracefullyAcrossAllPacks() {
        val openApp = Action.OpenApp("com.example.demo")
        for (pack in QuickBallIconPack.entries) {
            assertEquals(openApp.icon, QuickBallIconResolver.resolveIcon(openApp, pack))
        }
    }
}
