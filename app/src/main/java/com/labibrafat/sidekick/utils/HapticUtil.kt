// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.utils

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType as ComposeHapticFeedbackType

object HapticUtil {
    val isAppHapticsEnabled = mutableStateOf(true)

    fun gate(context: Context, delegate: HapticFeedback): HapticFeedback =
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: ComposeHapticFeedbackType) {
                if (!isAppHapticsEnabled.value) return
                delegate.performHapticFeedback(hapticFeedbackType)
            }
        }

    fun performUIHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun performSliderHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun performVirtualKeyHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun performCustomHaptic(
        context: Context,
        strength: Float,
        explicitTrigger: Boolean = false,
    ) {
        if (!isAppHapticsEnabled.value) return
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return

        val clampedStrength = strength.coerceIn(0.01f, 1.0f)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val primitive = if (clampedStrength < 0.35f &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
                ) {
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                } else if (clampedStrength < 0.75f &&
                    vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
                ) {
                    VibrationEffect.Composition.PRIMITIVE_TICK
                } else if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                } else {
                    null
                }

                if (primitive != null) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(primitive, clampedStrength)
                        .compose()
                    vibrateWithAttributes(vibrator, effect, explicitTrigger)
                    return
                }
            } catch (_: Exception) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val effect = if (clampedStrength < 0.5f) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            }
            vibrateWithAttributes(vibrator, effect, explicitTrigger)
            return
        }

        val effect = if (vibrator.hasAmplitudeControl()) {
            val amplitude = (clampedStrength * clampedStrength * 255).toInt().coerceIn(1, 255)
            VibrationEffect.createOneShot(12, amplitude)
        } else {
            VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        vibrateWithAttributes(vibrator, effect, explicitTrigger)
    }

    private fun vibrateWithAttributes(
        vibrator: Vibrator,
        effect: VibrationEffect,
        explicitTrigger: Boolean = false,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val usage = if (explicitTrigger) VibrationAttributes.USAGE_MEDIA else VibrationAttributes.USAGE_TOUCH
            val attrs = VibrationAttributes.Builder().setUsage(usage).build()
            vibrator.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, attrs)
        }
    }

    enum class QuickBallHapticRole {
        TOUCH_DOWN,
        OPEN_MENU,
        HOVER_STEP,
        COMMIT_SINGLE,
        COMMIT_DOUBLE,
        THRESHOLD,
        PREVIEW,
    }

    fun performQuickBallHaptic(
        context: Context,
        intensity: String,
        role: QuickBallHapticRole,
    ) {
        if (!isAppHapticsEnabled.value) return
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return

        val level = when (intensity.uppercase()) {
            "LIGHT" -> 0
            "STRONG" -> 2
            else -> 1 // MEDIUM
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val hasLowTick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
                val hasTick = vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
                val hasClick = vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
                val hasThud = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)

                val composition = VibrationEffect.startComposition()
                var added = false

                fun addBestTick(strength: Float) {
                    when {
                        level == 0 && hasLowTick -> {
                            composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, strength)
                            added = true
                        }
                        hasTick -> {
                            composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, strength)
                            added = true
                        }
                        hasClick -> {
                            composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, strength * 0.7f)
                            added = true
                        }
                    }
                }

                fun addBestClick(strength: Float, delayMs: Int = 0, addThud: Boolean = false) {
                    if (hasClick) {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, strength, delayMs)
                        added = true
                        if (addThud && hasThud) {
                            composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.75f, 0)
                        }
                    } else if (hasTick) {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, strength, delayMs)
                        added = true
                    }
                }

                when (role) {
                    QuickBallHapticRole.TOUCH_DOWN -> {
                        when (level) {
                            0 -> addBestTick(0.40f)
                            1 -> addBestTick(0.65f)
                            else -> addBestClick(0.80f)
                        }
                    }
                    QuickBallHapticRole.HOVER_STEP -> {
                        when (level) {
                            0 -> {
                                if (hasTick) {
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.36f)
                                    added = true
                                } else {
                                    addBestTick(0.50f)
                                }
                            }
                            1 -> {
                                if (hasTick) {
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.68f)
                                    added = true
                                } else {
                                    addBestClick(0.65f)
                                }
                            }
                            else -> addBestClick(0.92f)
                        }
                    }
                    QuickBallHapticRole.OPEN_MENU -> {
                        when (level) {
                            0 -> addBestTick(0.50f)
                            1 -> addBestClick(0.72f)
                            else -> addBestClick(1.0f, addThud = true)
                        }
                    }
                    QuickBallHapticRole.THRESHOLD,
                    QuickBallHapticRole.PREVIEW,
                    QuickBallHapticRole.COMMIT_SINGLE,
                    -> {
                        when (level) {
                            0 -> addBestTick(0.52f)
                            1 -> addBestClick(0.72f)
                            else -> addBestClick(1.0f, addThud = true)
                        }
                    }
                    QuickBallHapticRole.COMMIT_DOUBLE -> {
                        when (level) {
                            0 -> {
                                if (hasTick) {
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.40f)
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f, 65)
                                    added = true
                                }
                            }
                            1 -> {
                                if (hasClick) {
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.60f)
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.78f, 65)
                                    added = true
                                } else if (hasTick) {
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.65f)
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.85f, 65)
                                    added = true
                                }
                            }
                            else -> {
                                if (hasClick) {
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f)
                                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 70)
                                    if (hasThud) {
                                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.80f, 0)
                                    }
                                    added = true
                                }
                            }
                        }
                    }
                }

                if (added) {
                    vibrateWithAttributes(vibrator, composition.compose())
                    return
                }
            } catch (_: Exception) {}
        }

        // Legacy fallback for Android O - Q or devices without composition primitives
        val baseAmp = when (level) {
            0 -> 70
            1 -> 155
            else -> 255
        }
        val baseDur = when (level) {
            0 -> 10L
            1 -> 16L
            else -> 24L
        }
        val effect = if (role == QuickBallHapticRole.COMMIT_DOUBLE) {
            val secondAmp = (baseAmp * 1.15f).toInt().coerceAtMost(255)
            VibrationEffect.createWaveform(
                longArrayOf(0L, baseDur, 65L, baseDur + 4L),
                intArrayOf(0, baseAmp, 0, secondAmp),
                -1,
            )
        } else {
            val stepDur = if (role == QuickBallHapticRole.HOVER_STEP || role == QuickBallHapticRole.TOUCH_DOWN) {
                (baseDur - 2L).coerceAtLeast(8L)
            } else {
                baseDur
            }
            val stepAmp = if (role == QuickBallHapticRole.HOVER_STEP || role == QuickBallHapticRole.TOUCH_DOWN) {
                (baseAmp * 0.85f).toInt().coerceAtLeast(45)
            } else {
                baseAmp
            }
            VibrationEffect.createOneShot(stepDur, stepAmp)
        }
        vibrateWithAttributes(vibrator, effect)
    }
}
