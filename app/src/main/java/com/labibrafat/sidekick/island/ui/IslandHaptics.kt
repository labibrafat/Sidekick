package com.labibrafat.sidekick.island.ui

import android.content.Context

object IslandHaptics {
    fun tap(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.tap(context)
    fun touchDown(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.touchDown(context)
    fun dragStep(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.dragStep(context)
    fun thresholdReached(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.thresholdReached(context)
    fun thresholdLeft(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.thresholdLeft(context)
    fun longPressRamp(context: Context, step: Int) = com.labibrafat.sidekick.utils.IslandHaptics.longPressRamp(context, step)
    fun longPress(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.longPress(context)
    fun commit(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.commit(context)
    fun wiggle(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.wiggle(context)
    fun button(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.button(context)
    fun scrollTick(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.scrollTick(context)
    fun sliderStep(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.sliderStep(context)
    fun holdRumbleStart(context: Context, durationMs: Long) = com.labibrafat.sidekick.utils.IslandHaptics.holdRumbleStart(context, durationMs)
    fun holdRumbleStop(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.holdRumbleStop(context)
    fun holdTickRampStart(context: Context, durationMs: Long) = com.labibrafat.sidekick.utils.IslandHaptics.holdTickRampStart(context, durationMs)
    fun openClick(context: Context) = com.labibrafat.sidekick.utils.IslandHaptics.openClick(context)
}
