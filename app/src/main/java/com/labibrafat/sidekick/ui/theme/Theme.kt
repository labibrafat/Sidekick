/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Theme
 * File: Theme.kt
 * Description: Material 3 Expressive theme with dynamic color and custom typography.
 */

package com.labibrafat.sidekick.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.labibrafat.sidekick.utils.HapticUtil

private val DarkColorScheme =
    darkColorScheme(
        primary = Purple80,
        secondary = PurpleGrey80,
        tertiary = Pink80,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Purple40,
        secondary = PurpleGrey40,
        tertiary = Pink40,
        surfaceContainer = Color(0xFFF2EFF7),
        surfaceBright = Color.White,
    )

private fun applyPitchBlack(scheme: androidx.compose.material3.ColorScheme): androidx.compose.material3.ColorScheme =
    scheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerLow = Color(0xFF060608),
        surfaceBright = Color(0xFF0C0C10),
        surfaceContainerHigh = Color(0xFF14141A),
        surfaceContainerHighest = Color(0xFF1C1C23),
    )

@Composable
fun SidekickTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pitchBlackTheme: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                val dynamicScheme =
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                when {
                    darkTheme && pitchBlackTheme -> applyPitchBlack(dynamicScheme)
                    !darkTheme -> dynamicScheme.copy(
                        surfaceBright = Color.White,
                    )
                    else -> dynamicScheme
                }
            }

            darkTheme -> {
                if (pitchBlackTheme) {
                    applyPitchBlack(DarkColorScheme)
                } else {
                    DarkColorScheme
                }
            }

            else -> LightColorScheme
        }

    val gatedHaptics = HapticUtil.gate(LocalContext.current, LocalHapticFeedback.current)
    CompositionLocalProvider(LocalHapticFeedback provides gatedHaptics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

@Composable
fun EssentialsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pitchBlackTheme: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) = SidekickTheme(darkTheme, pitchBlackTheme, dynamicColor, content)
