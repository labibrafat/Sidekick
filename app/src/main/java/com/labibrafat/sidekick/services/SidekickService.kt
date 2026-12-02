// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.services.handlers.SidekickHandler
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SidekickService : AccessibilityService() {

    private val settings by lazy { SettingsRepository(this) }
    private val sidekickHandler by lazy { SidekickHandler(this) }
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val mainHandler = Handler(Looper.getMainLooper())
    private val packageResolutionEpoch = AtomicLong(0L)
    private var packageResolutionJob: Job? = null
    private var screenReceiver: BroadcastReceiver? = null

    private val unlockRecheckRunnable = Runnable {
        sidekickHandler.updateState()
    }

    internal data class CameraFlashInfo(
        val hasFlash: Boolean,
        val lensFacing: Int?,
    )

    internal interface TorchGateway {
        fun getCameraIds(): Array<String>
        fun getCameraFlashInfo(cameraId: String): CameraFlashInfo?
        fun setTorchMode(cameraId: String, enabled: Boolean)
        fun registerCallback(
            onChanged: (cameraId: String, enabled: Boolean) -> Unit,
            onUnavailable: (cameraId: String) -> Unit,
        ): () -> Unit
    }

    private class AndroidTorchGateway(context: Context) : TorchGateway {
        private val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

        override fun getCameraIds(): Array<String> =
            camManager?.cameraIdList ?: emptyArray()

        override fun getCameraFlashInfo(cameraId: String): CameraFlashInfo? {
            val manager = camManager ?: return null
            return runCatching {
                val characteristics = manager.getCameraCharacteristics(cameraId)
                CameraFlashInfo(
                    hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true,
                    lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING),
                )
            }.getOrNull()
        }

        override fun setTorchMode(cameraId: String, enabled: Boolean) {
            camManager?.setTorchMode(cameraId, enabled)
        }

        override fun registerCallback(
            onChanged: (cameraId: String, enabled: Boolean) -> Unit,
            onUnavailable: (cameraId: String) -> Unit,
        ): () -> Unit {
            val manager = camManager ?: return {}
            val callback = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    onChanged(cameraId, enabled)
                }

                override fun onTorchModeUnavailable(cameraId: String) {
                    onUnavailable(cameraId)
                }
            }
            manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
            return { manager.unregisterTorchCallback(callback) }
        }
    }

    class FlashlightController internal constructor(private val gateway: TorchGateway) {
        constructor(context: Context) : this(AndroidTorchGateway(context))

        @Volatile
        var isTorchOn: Boolean = false
            private set

        @Volatile
        private var pendingTargetOn: Boolean? = null

        @Volatile
        internal var torchCameraId: String? = resolveTorchCameraId()
            private set

        private var unregisterCallback: (() -> Unit)? = null

        init {
            unregisterCallback = runCatching {
                gateway.registerCallback(
                    onChanged = { cameraId, enabled ->
                        if (cameraId == torchCameraId) {
                            isTorchOn = enabled
                            pendingTargetOn = null
                        }
                    },
                    onUnavailable = { cameraId ->
                        if (cameraId == torchCameraId) {
                            isTorchOn = false
                            pendingTargetOn = null
                            torchCameraId = null
                        }
                    },
                )
            }.getOrNull()
        }

        fun unregister() {
            runCatching { unregisterCallback?.invoke() }
            unregisterCallback = null
        }

        private fun resolveTorchCameraId(): String? {
            val ids = runCatching { gateway.getCameraIds() }.getOrElse { return null }
            var fallbackFlashCameraId: String? = null
            for (id in ids) {
                val info = gateway.getCameraFlashInfo(id) ?: continue
                if (!info.hasFlash) continue
                if (info.lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallbackFlashCameraId == null) {
                    fallbackFlashCameraId = id
                }
            }
            return fallbackFlashCameraId
        }

        fun setTorch(enabled: Boolean): Boolean {
            val cameraId = torchCameraId ?: resolveTorchCameraId()?.also { torchCameraId = it } ?: return false
            pendingTargetOn = enabled
            val succeeded = runCatching {
                gateway.setTorchMode(cameraId, enabled)
                true
            }.getOrDefault(false)
            if (!succeeded) {
                pendingTargetOn = null
            }
            return succeeded
        }

        fun toggleFlashlight(): Boolean? {
            val target = !(pendingTargetOn ?: isTorchOn)
            return if (setTorch(target)) target else null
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
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiver = receiver
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!settings.isQuickBallEnabled()) {
            sidekickHandler.updateState()
            return
        }

        val eventType = event.eventType
        val candidatePackage =
            if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                event.packageName?.toString()
            } else {
                null
            }
        if (candidatePackage == null || isTransientSystemPackage(candidatePackage)) {
            resolveActivePackageAsync()
        } else {
            packageResolutionEpoch.incrementAndGet()
            packageResolutionJob?.cancel()
            sidekickHandler.onForegroundPackage(candidatePackage)
        }

        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            sidekickHandler.onWindowsChanged()
        }
    }

    private fun isTransientSystemPackage(pkg: String): Boolean {
        if (pkg == "android" || pkg == "com.android.systemui") return true
        val imePkg = runCatching {
            val imeId = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            imeId?.let { ComponentName.unflattenFromString(it)?.packageName }
        }.getOrNull()
        return pkg == imePkg
    }

    private fun extractPackageNameSafely(nodeProvider: () -> AccessibilityNodeInfo?): String? {
        var node: AccessibilityNodeInfo? = null
        return try {
            node = nodeProvider()
            node?.packageName?.toString()
        } catch (_: Exception) {
            null
        } finally {
            @Suppress("DEPRECATION")
            runCatching { node?.recycle() }
        }
    }

    private fun resolveActivePackageAsync() {
        val requestEpoch = packageResolutionEpoch.incrementAndGet()
        packageResolutionJob?.cancel()
        packageResolutionJob = serviceScope.launch {
            val activePkg = withContext(Dispatchers.Default) {
                try {
                    val windowList = windows
                    val focusedAppWindow =
                        windowList?.firstOrNull {
                            it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused
                        }
                    val focusedAppPkg = focusedAppWindow?.let { w -> extractPackageNameSafely { w.root } }
                    if (!focusedAppPkg.isNullOrBlank()) {
                        focusedAppPkg
                    } else {
                        val activeRootPkg = extractPackageNameSafely { rootInActiveWindow }
                        if (!activeRootPkg.isNullOrBlank() && activeRootPkg != "com.android.systemui") {
                            activeRootPkg
                        } else {
                            windowList?.firstOrNull {
                                it.type == AccessibilityWindowInfo.TYPE_APPLICATION
                            }?.let { w ->
                                extractPackageNameSafely { w.root }
                            }
                        }
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (requestEpoch == packageResolutionEpoch.get() && !activePkg.isNullOrBlank()) {
                sidekickHandler.onForegroundPackage(activePkg)
            }
        }
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        sidekickHandler.onConfigurationChanged(newConfig)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
        }
        return super.onUnbind(intent)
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
