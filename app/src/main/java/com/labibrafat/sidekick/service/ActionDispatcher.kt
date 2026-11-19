package com.labibrafat.sidekick.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import com.labibrafat.sidekick.data.SidekickAction

class ActionDispatcher(private val service: AccessibilityService) {

    private val cameraManager by lazy {
        service.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }

    private var isTorchOn = false

    init {
        cameraManager?.registerTorchCallback(object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                isTorchOn = enabled
            }
        }, null)
    }

    fun execute(action: SidekickAction) {
        when (action) {
            is SidekickAction.Home -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
            is SidekickAction.Back -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
            is SidekickAction.RecentApps -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            }
            is SidekickAction.Notifications -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            }
            is SidekickAction.QuickSettings -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            }
            is SidekickAction.LockScreen -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
            is SidekickAction.PowerDialog -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            }
            is SidekickAction.TakeScreenshot -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            is SidekickAction.SplitScreen -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                }
            }
            is SidekickAction.VolumePanel -> {
                val am = service.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
            }
            is SidekickAction.ToggleFlashlight -> {
                toggleTorch()
            }
            is SidekickAction.OpenApp -> {
                service.packageManager.getLaunchIntentForPackage(action.packageName)?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ActionTrampolineActivity.start(service, it)
                }
            }
            is SidekickAction.None -> Unit
        }
    }

    private fun toggleTorch() {
        val cm = cameraManager ?: return
        try {
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            val nextState = !isTorchOn
            cm.setTorchMode(cameraId, nextState)
            isTorchOn = nextState
        } catch (_: Exception) {}
    }
}
