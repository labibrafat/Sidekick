package com.labibrafat.sidekick

import android.content.res.Configuration
import com.labibrafat.sidekick.ui.features.system.quickball.MenuConnectorStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallBallStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallColors
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallIconPack
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillColorMode
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallPillStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallShortcutStyle
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallTheme
import com.labibrafat.sidekick.utils.ColorUtil
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallThemeAndUtilsTest {

    @Test
    fun testResolveIsDarkThemeRespectsExplicitAndSystemModes() {
        assertFalse(QuickBallTheme.resolveIsDarkTheme("LIGHT", Configuration.UI_MODE_NIGHT_YES))
        assertTrue(QuickBallTheme.resolveIsDarkTheme("DARK", Configuration.UI_MODE_NIGHT_NO))
        assertTrue(QuickBallTheme.resolveIsDarkTheme("SYSTEM", Configuration.UI_MODE_NIGHT_YES))
        assertFalse(QuickBallTheme.resolveIsDarkTheme("SYSTEM", Configuration.UI_MODE_NIGHT_NO))
    }

    @Test
    fun testContrastForegroundShiftsSameColorCustomWhiteOnLightSurface() {
        val white = 0xFFFFFFFF.toInt()
        val nearWhiteSurface = 0xFFF7F7F7.toInt()
        val adjusted = QuickBallTheme.ensureContrastForeground(white, nearWhiteSurface, minContrast = 3.0)
        assertTrue(
            "Expected contrast >= 3.0, got ${QuickBallTheme.contrastRatio(adjusted, nearWhiteSurface)}",
            QuickBallTheme.contrastRatio(adjusted, nearWhiteSurface) >= 3.0,
        )
    }

    @Test
    fun testMinimalBallUsesContrastingIconOnBrightDynamicAccent() {
        val brightAccent = 0xFFD0BCFF.toInt()
        val darkSurface = 0xFF1E1B24.toInt()
        val colors = QuickBallColors(
            surfaceColor = darkSurface,
            accentColor = brightAccent,
            borderColor = brightAccent,
            contentColor = brightAccent,
            ballColor = darkSurface,
            ballIconColor = brightAccent,
            ballBorderColor = brightAccent,
            connectorColor = brightAccent,
            pillColor = brightAccent,
        )
        val minimalFill = QuickBallTheme.resolveBallFillColor(colors, QuickBallBallStyle.MINIMAL)
        val minimalIcon = QuickBallTheme.resolveBallIconColor(colors, QuickBallBallStyle.MINIMAL)
        assertEquals(brightAccent, minimalFill)
        assertTrue(
            "Minimal ball icon contrast too low",
            QuickBallTheme.contrastRatio(minimalIcon, minimalFill) >= 3.0,
        )
    }

    @Test
    fun testAllBallStylesMaintainReadableIconContrast() {
        val sampleThemes = listOf(
            QuickBallColors(
                surfaceColor = 0xFF181A20.toInt(),
                accentColor = 0xFF00E5FF.toInt(),
                borderColor = 0xFF3E4452.toInt(),
                contentColor = 0xFFF1F5F9.toInt(),
                ballColor = 0xFF181A20.toInt(),
                ballIconColor = 0xFFF1F5F9.toInt(),
                ballBorderColor = 0xFF00E5FF.toInt(),
                connectorColor = 0xFF00E5FF.toInt(),
                pillColor = 0xFF00E5FF.toInt(),
            ),
            QuickBallColors(
                surfaceColor = 0xFFF8FAFC.toInt(),
                accentColor = 0xFFFFD600.toInt(),
                borderColor = 0xFFCBD5E1.toInt(),
                contentColor = 0xFF0F172A.toInt(),
                ballColor = 0xFFF8FAFC.toInt(),
                ballIconColor = 0xFF0F172A.toInt(),
                ballBorderColor = 0xFF334155.toInt(),
                connectorColor = 0xFF0F172A.toInt(),
                pillColor = 0xFFFFD600.toInt(),
            ),
        )

        for (palette in sampleThemes) {
            for (style in QuickBallBallStyle.entries) {
                val fill = QuickBallTheme.resolveBallFillColor(palette, style)
                val icon = QuickBallTheme.resolveBallIconColor(palette, style)
                val ratio = QuickBallTheme.contrastRatio(icon, fill)
                assertTrue(
                    "Style $style failed contrast check (ratio=$ratio)",
                    ratio >= 3.0,
                )
            }
        }
    }

    @Test
    fun testPureKotlinHsvRgbRoundTripAndHexParsing() {
        val samples = listOf(
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF0000FF.toInt(),
            0xFF00E5FF.toInt(),
            0xFFFF9800.toInt(),
            0xFF7C4DFF.toInt(),
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
        )
        for (argb in samples) {
            val (h, s, v) = QuickBallTheme.argbToHsv(argb)
            val reconstructed = QuickBallTheme.hsvToArgb(h, s, v)
            assertTrue(abs(((argb ushr 16) and 0xFF) - ((reconstructed ushr 16) and 0xFF)) <= 2)
            assertTrue(abs(((argb ushr 8) and 0xFF) - ((reconstructed ushr 8) and 0xFF)) <= 2)
            assertTrue(abs((argb and 0xFF) - (reconstructed and 0xFF)) <= 2)
        }

        assertEquals(0xFFFF5722.toInt(), QuickBallTheme.parseHexColorOrNull("#FF5722"))
        assertEquals(0xFF00E5FF.toInt(), QuickBallTheme.parseHexColorOrNull("00e5ff"))
        assertNull(QuickBallTheme.parseHexColorOrNull("#bad"))
        assertNull(QuickBallTheme.parseHexColorOrNull("#ZZZZZZ"))
        assertEquals("#00E5FF", QuickBallTheme.formatHexRgb(0x8000E5FF.toInt()))
    }

    @Test
    fun testResolvePillColorsForAllModes() {
        val baseThemePill = 0xFF3F51B5.toInt()
        val sampleBorder = 0xFF8899AA.toInt()

        val (matchColor, matchBorder) = QuickBallTheme.resolvePillColors(
            basePillColor = baseThemePill,
            pillColorMode = QuickBallPillColorMode.MATCH_THEME,
            pillCustomHex = "#FF1744",
            isDark = true,
            isBorderEnabled = false,
            baseBorderColor = sampleBorder,
        )
        assertEquals(baseThemePill, matchColor)
        assertEquals(0, matchBorder)

        val (_, matchEnabledBorder) = QuickBallTheme.resolvePillColors(
            basePillColor = baseThemePill,
            pillColorMode = QuickBallPillColorMode.MATCH_THEME,
            pillCustomHex = "#FF1744",
            isDark = true,
            isBorderEnabled = true,
            baseBorderColor = sampleBorder,
        )
        assertEquals(sampleBorder, matchEnabledBorder)

        val (contrastDarkColor, contrastDarkBorder) = QuickBallTheme.resolvePillColors(
            basePillColor = baseThemePill,
            pillColorMode = QuickBallPillColorMode.HIGH_CONTRAST,
            pillCustomHex = "#FF1744",
            isDark = true,
            isBorderEnabled = false,
            baseBorderColor = sampleBorder,
        )
        assertNotEquals(baseThemePill, contrastDarkColor)
        assertTrue(((contrastDarkBorder ushr 24) and 0xFF) > 0)
        assertTrue(QuickBallTheme.contrastRatio(contrastDarkBorder or 0xFF000000.toInt(), contrastDarkColor) >= 4.5)

        val (contrastLightColor, contrastLightBorder) = QuickBallTheme.resolvePillColors(
            basePillColor = baseThemePill,
            pillColorMode = QuickBallPillColorMode.HIGH_CONTRAST,
            pillCustomHex = "#FF1744",
            isDark = false,
            isBorderEnabled = false,
            baseBorderColor = sampleBorder,
        )
        assertNotEquals(contrastDarkColor, contrastLightColor)
        assertTrue(((contrastLightBorder ushr 24) and 0xFF) > 0)
        assertTrue(QuickBallTheme.contrastRatio(contrastLightBorder or 0xFF000000.toInt(), contrastLightColor) >= 4.5)

        val (customColor, customBorder) = QuickBallTheme.resolvePillColors(
            basePillColor = baseThemePill,
            pillColorMode = QuickBallPillColorMode.CUSTOM,
            pillCustomHex = "#FF1744",
            isDark = true,
            isBorderEnabled = false,
            baseBorderColor = sampleBorder,
        )
        assertEquals(0xFFFF1744.toInt(), customColor)
        assertTrue(((customBorder ushr 24) and 0xFF) > 0)

        val (invalidCustomFallback, _) = QuickBallTheme.resolvePillColors(
            basePillColor = baseThemePill,
            pillColorMode = QuickBallPillColorMode.CUSTOM,
            pillCustomHex = "not-a-color",
            isDark = true,
            isBorderEnabled = false,
            baseBorderColor = sampleBorder,
        )
        assertEquals(baseThemePill, invalidCustomFallback)
    }

    @Test
    fun testExpandedStyleEnumsCountsAndFallback() {
        assertEquals(10, QuickBallBallStyle.entries.size)
        assertEquals(11, QuickBallPillStyle.entries.size)
        assertEquals(8, QuickBallShortcutStyle.entries.size)
        assertEquals(20, MenuConnectorStyle.entries.size)
        assertEquals(5, QuickBallIconPack.entries.size)
        assertEquals(3, QuickBallPillColorMode.entries.size)

        assertEquals(QuickBallPillStyle.HYPEROS_NOTCH, QuickBallPillStyle.fromName("hyperos_notch"))
        assertEquals(QuickBallPillStyle.CYBER_BLADE, QuickBallPillStyle.fromName("cyber_blade"))
        assertEquals(QuickBallPillStyle.MIUI_ARC, QuickBallPillStyle.fromName("UNKNOWN_PILL"))
        assertEquals(QuickBallBallStyle.CONCENTRIC, QuickBallBallStyle.fromName("concentric"))
        assertEquals(QuickBallBallStyle.CLASSIC, QuickBallBallStyle.fromName("UNKNOWN_STYLE"))
        assertEquals(QuickBallShortcutStyle.DIAMOND_TILES, QuickBallShortcutStyle.fromName("diamond_tiles"))
        assertEquals(MenuConnectorStyle.CIRCUIT_TRACE, MenuConnectorStyle.fromName("circuit_trace"))
        assertEquals(QuickBallIconPack.SHARP_TECH, QuickBallIconPack.fromName("sharp_tech"))
        assertEquals(QuickBallPillColorMode.HIGH_CONTRAST, QuickBallPillColorMode.fromName("high_contrast"))
    }

    @Test
    fun testPastelColorForIntMinValueHashDoesNotThrow() {
        assertEquals(Int.MIN_VALUE, "polygenelubricants".hashCode())
        assertNotNull(ColorUtil.getPastelColorFor("polygenelubricants"))
        assertNotNull(ColorUtil.getPastelColorFor(Int.MIN_VALUE))
    }

    @Test
    fun testContrastingOnColorUsesPerceptualThresholdOnMidLightAccents() {
        val midOrange = 0xFFFF9800.toInt() // luminance ~ 0.43 -> dark text
        val midCyan = 0xFF26C6DA.toInt() // luminance ~ 0.48 -> dark text
        val midTeal = 0xFF26A69A.toInt() // luminance ~ 0.31 -> dark text (previously failed with 0.35!)
        val deepBlue = 0xFF1A237E.toInt() // luminance ~ 0.03 -> white text

        assertEquals(0xFF1C1B1F.toInt(), QuickBallTheme.contrastingOnColor(midOrange))
        assertEquals(0xFF1C1B1F.toInt(), QuickBallTheme.contrastingOnColor(midCyan))
        assertEquals(0xFF1C1B1F.toInt(), QuickBallTheme.contrastingOnColor(midTeal))
        assertEquals(0xFFFFFFFF.toInt(), QuickBallTheme.contrastingOnColor(deepBlue))
    }
}
