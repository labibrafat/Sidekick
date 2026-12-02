// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

object ColorUtil {
    private val pastelColors =
        listOf(
            Color(0xFFF8BBD0),
            Color(0xFFE1BEE7),
            Color(0xFFD1C4E9),
            Color(0xFFC5CAE9),
            Color(0xFFBBDEFB),
            Color(0xFFB3E5FC),
            Color(0xFFB2EBF2),
            Color(0xFFB2DFDB),
            Color(0xFFC8E6C9),
            Color(0xFFDCEDC8),
            Color(0xFFF0F4C3),
            Color(0xFFFFF9C4),
            Color(0xFFFFECB3),
            Color(0xFFFFE0B2),
            Color(0xFFFFCCBC),
            Color(0xFFD7CCC8),
            Color(0xFFCFD8DC),
        )

    fun getPastelColorFor(key: Any): Color {
        val hash = key.hashCode() and 0x7fffffff
        val index = hash % pastelColors.size
        return pastelColors[index]
    }

    fun toRichColor(color: Color): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = (hsv[1] * 2.5f).coerceIn(0.6f, 1f)
        hsv[2] = (hsv[2] * 0.65f).coerceIn(0.2f, 0.75f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    fun getVibrantColorFor(key: Any): Color {
        val baseColor = getPastelColorFor(key)
        return toRichColor(baseColor)
    }
}
