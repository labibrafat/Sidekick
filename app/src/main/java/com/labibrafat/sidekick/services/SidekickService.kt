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
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat
import com.labibrafat.sidekick.services.handlers.SidekickHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class SidekickService : AccessibilityService() {

    private val sidekickHandler by lazy { SidekickHandler(this) }
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isResolvingPackage = AtomicBoolean(false)
    private var screenReceiver: BroadcastReceiver? = null

    private val unlockRecheckRunnable = Runnable {
        sidekickHandler.updateState()
    }

    class FlashlightController(private val context: Context) {
        @Volatile
        var isTorchOn: Boolean = false
            private set

        private val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        private val torchCallback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                isTorchOn = enabled
            }
        }

        init {
            runCatching {
                camManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            }
        }

        fun unregister() {
            runCatching { camManager?.unregisterTorchCallback(torchCallback) }
        }

        private fun findTorchCameraId(manager: CameraManager): String? =
            manager.cameraIdList.firstOrNull { id ->
                runCatching {
                    manager.getCameraCharacteristics(id)
                        .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }.getOrDefault(false)
            } ?: manager.cameraIdList.firstOrNull()

        fun setTorch(enabled: Boolean) {
            val manager = camManager ?: return
            runCatching {
                val cameraId = findTorchCameraId(manager) ?: return
                isTorchOn = enabled
                manager.setTorchMode(cameraId, enabled)
            }
        }

        fun toggleFlashlight() {
            setTorch(!isTorchOn)
        }
    }

    val flashlightHandler by lazy { FlashlightController(this) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        // Warm up FlashlightController early so TorchCallback receives initial torch state before first tap.
        flashlightHandler
        runCatching {
            serviceInfo = serviceInfo?.apply {
                flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            }
        }
        registerScreenReceiver()
        sidekickHandler.init()
    }

    private fun registerScreenReceiver() {
        if (screenReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        mainHandler.removeCallbacks(unlockRecheckRunnable)
                        sidekickHandler.onScreenOff()
                    }
                    Intent.ACTION_SCREEN_ON,
                    Intent.ACTION_USER_PRESENT,
                    -> {
                        sidekickHandler.updateState()
                        mainHandler.removeCallbacks(unlockRecheckRunnable)
                        mainHandler.postDelayed(unlockRecheckRunnable, 250L)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        screenReceiver = receiver
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val trustsEventPackage = event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        val detectedPackage = if (trustsEventPackage) event.packageName?.toString() else null
        if (detectedPackage == null || detectedPackage == "android") {
            resolveActivePackageAsync()
        } else if (detectedPackage != packageName) {
            sidekickHandler.onForegroundPackage(detectedPackage)
        }

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            sidekickHandler.onWindowsChanged()
        }
    }

    private fun resolveActivePackageAsync() {
        if (!isResolvingPackage.compareAndSet(false, true)) return
        serviceScope.launch {
            try {
                val activePkg = withContext(Dispatchers.Default) {
                    try {
                        windows
                            ?.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }
                            ?.root?.packageName?.toString()
                            ?: rootInActiveWindow?.packageName?.toString()
                            ?: windows?.firstOrNull { it.isFocused }?.root?.packageName?.toString()
                    } catch (_: Exception) {
                        null
                    }
                }
                if (!activePkg.isNullOrBlank() && activePkg != packageName) {
                    sidekickHandler.onForegroundPackage(activePkg)
                }
            } finally {
                isResolvingPackage.set(false)
            }
        }
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        sidekickHandler.onConfigurationChanged(newConfig)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        screenReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
            screenReceiver = null
        }
        serviceScope.cancel()
        flashlightHandler.unregister()
        sidekickHandler.destroy()
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun updateQuickBallState() {
        sidekickHandler.updateState()
    }

    companion object {
        var instance: SidekickService? = null

        fun updateQuickBallState() {
            instance?.updateQuickBallState()
        }
    }
}
