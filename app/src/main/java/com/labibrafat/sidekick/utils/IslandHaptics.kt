package com.labibrafat.sidekick.utils

import android.content.Context
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.HapticFeedbackType

object IslandHaptics {
    private fun intensityOf(context: Context): String =
        SettingsRepository(context).getQuickBallHapticIntensity()

    fun tap(context: Context) = HapticUtil.performHapticForService(context, HapticFeedbackType.CLICK)

    fun touchDown(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.TOUCH_DOWN)

    fun dragStep(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.HOVER_STEP)

    fun thresholdReached(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.THRESHOLD)

    fun thresholdLeft(context: Context) = HapticUtil.performCustomHaptic(context, 0.12f)
    fun longPressRamp(context: Context, step: Int) = HapticUtil.performCustomHaptic(context, RAMP[step])
    fun longPress(context: Context) = HapticUtil.performStrongTickHaptic(context)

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

    fun wiggle(context: Context) = HapticUtil.performCustomHaptic(context, 0.15f)
    fun button(context: Context) = HapticUtil.performCustomHaptic(context, 0.5f)
    fun scrollTick(context: Context) = HapticUtil.performCustomHaptic(context, 0.55f)
    fun sliderStep(context: Context) = HapticUtil.performCustomHaptic(context, 0.2f)

    fun holdRumbleStart(context: Context, durationMs: Long) = HapticUtil.startRampingHoldHaptic(context, durationMs)
    fun holdRumbleStop(context: Context) = HapticUtil.stopHoldHaptic(context)
    fun holdTickRampStart(context: Context, durationMs: Long) = HapticUtil.startTickRampHaptic(context, durationMs)

    fun openClick(context: Context) =
        HapticUtil.performQuickBallHaptic(context, intensityOf(context), HapticUtil.QuickBallHapticRole.OPEN_MENU)

    private val RAMP = floatArrayOf(0.18f, 0.42f, 0.70f)
    val RAMP_DELAYS_MS = longArrayOf(110L, 100L, 90L)
}
