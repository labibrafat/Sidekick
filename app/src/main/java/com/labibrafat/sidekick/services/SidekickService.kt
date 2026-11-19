/*
 * Copyright (c) 2026 sameerasw.com / Labib Rafat
 * License: MIT License
 *
 * Feature Module: Background Services
 * File: SidekickService.kt
 * Description: Accessibility service hosting the Quick Ball overlay handler and gesture coordinator.
 */

package com.labibrafat.sidekick.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.res.Configuration
import android.hardware.camera2.CameraManager
import android.view.accessibility.AccessibilityEvent
import com.labibrafat.sidekick.services.handlers.QuickBallHandler

class SidekickService : AccessibilityService() {

    private val quickBallHandler by lazy { QuickBallHandler(this) }

    class FlashlightController(private val context: Context) {
        var isTorchOn: Boolean = false

        init {
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            try {
                camManager?.registerTorchCallback(object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        isTorchOn = enabled
                    }
                }, null)
            } catch (_: Exception) {}
        }

        fun toggleFlashlight() {
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            try {
                val cameraId = camManager.cameraIdList.firstOrNull() ?: return
                isTorchOn = !isTorchOn
                camManager.setTorchMode(cameraId, isTorchOn)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val flashlightHandler by lazy { FlashlightController(this) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        quickBallHandler.init()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Foreground package inspections if needed
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        quickBallHandler.onConfigurationChanged(newConfig)
    }

    override fun onDestroy() {
        super.onDestroy()
        quickBallHandler.destroy()
        instance = null
    }

    fun updateQuickBallState() {
        quickBallHandler.updateState()
    }

    companion object {
        var instance: SidekickService? = null

        fun updateQuickBallState() {
            instance?.updateQuickBallState()
        }
    }
}
