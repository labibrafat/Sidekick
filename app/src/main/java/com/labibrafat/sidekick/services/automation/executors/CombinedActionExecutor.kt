/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Automation Executors
 * File: CombinedActionExecutor.kt
 * Description: Background action execution for system controls, camera, flashlight, media, and applications.
 */

package com.labibrafat.sidekick.services.automation.executors

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.ui.activities.LockscreenActionActivity
import com.labibrafat.sidekick.utils.HapticUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CombinedActionExecutor {
    private var isTorchOn = false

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
                is Action.ToggleVibrate -> toggleVibrate(context)
                is Action.MediaPlayPause -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                is Action.MediaNext -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                is Action.MediaPrevious -> sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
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
        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        try {
            val cameraId = camManager.cameraIdList.firstOrNull() ?: return
            isTorchOn = !isTorchOn
            camManager.setTorchMode(cameraId, isTorchOn)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setTorch(context: Context, on: Boolean) {
        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        try {
            val cameraId = camManager.cameraIdList.firstOrNull() ?: return
            isTorchOn = on
            camManager.setTorchMode(cameraId, on)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun toggleMute(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT) {
            audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
        } else {
            audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
        }
    }

    private fun toggleVibrate(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (audioManager.ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
            audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
        } else {
            audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
        }
    }

    private fun sendMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
