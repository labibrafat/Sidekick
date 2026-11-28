/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Automation Executors
 * File: CombinedActionExecutor.kt
 * Description: Background action execution for system controls, camera, flashlight, media, and applications.
 */

package com.labibrafat.sidekick.services.automation.executors

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.services.SidekickService
import com.labibrafat.sidekick.ui.activities.LockscreenActionActivity
import com.labibrafat.sidekick.utils.HapticUtil
import com.labibrafat.sidekick.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CombinedActionExecutor {
    @Volatile
    private var isTorchOn = false

    @Volatile
    private var torchCallbackRegistered = false

    private fun ensureTorchCallback(camManager: CameraManager) {
        if (torchCallbackRegistered) return
        synchronized(this) {
            if (torchCallbackRegistered) return
            runCatching {
                camManager.registerTorchCallback(
                    object : CameraManager.TorchCallback() {
                        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                            isTorchOn = enabled
                        }
                    },
                    Handler(Looper.getMainLooper()),
                )
                torchCallbackRegistered = true
            }
        }
    }

    private fun findTorchCameraId(camManager: CameraManager): String? =
        camManager.cameraIdList.firstOrNull { id ->
            runCatching {
                camManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }.getOrDefault(false)
        } ?: camManager.cameraIdList.firstOrNull()

    suspend fun execute(
        context: Context,
        action: Action,
    ) {
        withContext(Dispatchers.Main) {
            when (action) {
                is Action.ToggleFlashlight -> toggleTorch(context)
                is Action.TurnOnFlashlight -> setTorch(context, true)
                is Action.TurnOffFlashlight -> setTorch(context, false)
                is Action.OpenApp -> openApp(context, action.packageName)
                is Action.OpenCamera -> openCamera(context)
                is Action.OpenVideoCamera -> openVideoCamera(context)
                is Action.AIAssistant -> openAssistant(context)
                is Action.HapticVibration -> HapticUtil.performCustomHaptic(context, 0.6f)
                is Action.ToggleMute -> toggleMute(context)
                is Action.ToggleDoNotDisturb -> toggleDoNotDisturb(context)
                is Action.ToggleVibrate -> toggleVibrate(context)
                is Action.ToggleMediaVolume -> toggleMediaVolume(context)
                is Action.CycleSoundModes -> cycleSoundModes(context)
                is Action.MediaPlayPause -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                is Action.MediaNext -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                is Action.MediaPrevious -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                is Action.TurnOnAutoBrightness -> setAutoBrightness(context, true)
                is Action.TurnOffAutoBrightness -> setAutoBrightness(context, false)
                is Action.ToggleAutoBrightness -> setAutoBrightness(context, null)
                else -> {}
            }
        }
    }

    private fun openApp(context: Context, packageName: String) {
        if (packageName.isBlank()) return
        if (context !is android.app.Activity) {
            LockscreenActionActivity.start(context, Action.OpenApp(packageName))
        } else {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            }
        }
    }

    private fun openCamera(context: Context) {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    private fun openVideoCamera(context: Context) {
        val intent = Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    private fun openAssistant(context: Context) {
        val intent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    private fun toggleTorch(context: Context) {
        val fh = SidekickService.instance?.flashlightHandler
        if (fh != null) {
            fh.toggleFlashlight()
            return
        }
        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        ensureTorchCallback(camManager)
        runCatching {
            val cameraId = findTorchCameraId(camManager) ?: return
            val next = !isTorchOn
            isTorchOn = next
            camManager.setTorchMode(cameraId, next)
        }
    }

    private fun setTorch(context: Context, on: Boolean) {
        val fh = SidekickService.instance?.flashlightHandler
        if (fh != null) {
            fh.setTorch(on)
            return
        }
        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        ensureTorchCallback(camManager)
        runCatching {
            val cameraId = findTorchCameraId(camManager) ?: return
            isTorchOn = on
            camManager.setTorchMode(cameraId, on)
        }
    }

    private fun toggleMute(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null && !nm.isNotificationPolicyAccessGranted) {
            PermissionUtils.openNotificationPolicySettings(context)
            return
        }
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.ringerMode =
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_SILENT
            }
    }

    private fun toggleDoNotDisturb(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            PermissionUtils.openNotificationPolicySettings(context)
            return
        }
        val nextFilter =
            if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
        runCatching { nm.setInterruptionFilter(nextFilter) }
    }

    private fun toggleVibrate(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.ringerMode =
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_VIBRATE
            }
    }

    private fun toggleMediaVolume(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_TOGGLE_MUTE,
            AudioManager.FLAG_SHOW_UI,
        )
    }

    private fun cycleSoundModes(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canSilent = nm?.isNotificationPolicyAccessGranted == true
        val nextMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE ->
                if (canSilent) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { audioManager.ringerMode = nextMode }
    }

    private fun setAutoBrightness(context: Context, enable: Boolean?) {
        if (!PermissionUtils.canWriteSystemSettings(context)) {
            PermissionUtils.openWriteSettings(context)
            return
        }
        val resolver = context.contentResolver
        val currentMode = Settings.System.getInt(
            resolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
        val targetMode = when (enable) {
            true -> Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            false -> Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            null ->
                if (currentMode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                } else {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                }
        }
        runCatching {
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, targetMode)
        }
    }

    private fun sendMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
