// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.features.system.quickball

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.labibrafat.sidekick.R

@Keep
enum class QuickBallShortcutStyle(@field:StringRes val titleRes: Int) {
    FULL_BLEED(R.string.quick_ball_shortcut_style_full_bleed),
    CONTAINER_FRAME(R.string.quick_ball_shortcut_style_container),
    MONOCHROME(R.string.quick_ball_shortcut_style_monochrome),
    SQUIRCLE_TILES(R.string.quick_ball_shortcut_style_squircle),
    GLASS_RING(R.string.quick_ball_shortcut_style_glass_ring),
    SOLID_ACCENT(R.string.quick_ball_shortcut_style_solid_accent),
    FLOATING_ICON(R.string.quick_ball_shortcut_style_floating),
    DIAMOND_TILES(R.string.quick_ball_shortcut_style_diamond);

    companion object {
        fun fromName(name: String?): QuickBallShortcutStyle {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: FULL_BLEED
        }
    }
}
