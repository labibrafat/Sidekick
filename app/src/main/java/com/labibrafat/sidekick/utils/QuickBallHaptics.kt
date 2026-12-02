// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.utils

import android.content.Context
import com.labibrafat.sidekick.data.repository.SettingsRepository

object QuickBallHaptics {
    private fun intensityOf(context: Context): String =
        SettingsRepository(context).getQuickBallHapticIntensity()

    fun touchDown(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.TOUCH_DOWN)

    fun dragStep(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.HOVER_STEP)

    fun thresholdReached(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.THRESHOLD)

    fun commit(context: Context) {
        val settings = SettingsRepository(context)
        val intensity = settings.getQuickBallHapticIntensity()
        when (settings.getQuickBallLaunchHapticCount().uppercase()) {
            "NONE" -> Unit
            "SINGLE" -> HapticUtil.performQuickBallHaptic(context, intensity, HapticUtil.QuickBallHapticRole.COMMIT_SINGLE)
            else -> HapticUtil.performQuickBallHaptic(context, intensity, HapticUtil.QuickBallHapticRole.COMMIT_DOUBLE)
        }
    }

    fun previewIntensity(context: Context, intensity: String) {
        HapticUtil.performQuickBallHaptic(context, intensity, HapticUtil.QuickBallHapticRole.PREVIEW)
    }

    fun previewLaunchCount(context: Context, countMode: String) {
        val intensity = intensityOf(context)
        when (countMode.uppercase()) {
            "NONE" -> Unit
            "SINGLE" -> HapticUtil.performQuickBallHaptic(context, intensity, HapticUtil.QuickBallHapticRole.COMMIT_SINGLE)
            else -> HapticUtil.performQuickBallHaptic(context, intensity, HapticUtil.QuickBallHapticRole.COMMIT_DOUBLE)
        }
    }

    fun openClick(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.OPEN_MENU)
}
