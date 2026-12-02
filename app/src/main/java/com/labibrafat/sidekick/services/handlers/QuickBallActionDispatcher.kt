// Copyright (c) 2026 sameerasw.com / Labib Rafat - MIT License

package com.labibrafat.sidekick.services.handlers

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.os.Build
import android.os.Handler
import android.util.Log
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.data.repository.SettingsRepository
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.services.SidekickService
import com.labibrafat.sidekick.services.automation.executors.CombinedActionExecutor
import com.labibrafat.sidekick.services.automation.executors.CombinedActionExecutor.ExecutionOutcome
import com.labibrafat.sidekick.ui.activities.LockscreenActionActivity
import com.labibrafat.sidekick.ui.features.system.quickball.QuickBallHud
import com.labibrafat.sidekick.utils.QuickBallHaptics
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class QuickBallActionDispatcher(
    private val service: AccessibilityService,
    private val settings: SettingsRepository,
    private val keyguardManager: KeyguardManager?,
    private val handler: Handler,
) {
    companion object {
        private const val TAG = "QuickBallDispatcher"
        private const val COLLAPSE_BASE_DELAY_MS = 260L
        private const val COLLAPSE_STAGGER_MS = 18L
        private const val POST_SCREENSHOT_HUD_DELAY_MS = 350L
    }

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Unhandled error executing action", throwable)
    }
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + exceptionHandler)
    private var pendingScreenshotRunnable: Runnable? = null
    private var pendingPostScreenshotHudRunnable: Runnable? = null

    fun ensureActive() {
        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + exceptionHandler)
        }
    }

    fun cancelPending() {
        pendingScreenshotRunnable?.let { handler.removeCallbacks(it) }
        pendingScreenshotRunnable = null
        pendingPostScreenshotHudRunnable?.let { handler.removeCallbacks(it) }
        pendingPostScreenshotHudRunnable = null
    }

    fun destroy() {
        cancelPending()
        scope.cancel()
    }

    fun execute(action: Action, wasExpanded: Boolean) {
        if (settings.isQuickBallHaptic() && action !is Action.HapticVibration) {
            QuickBallHaptics.commit(service)
        }
        val isLocked = keyguardManager?.isKeyguardLocked == true
        if (opensUi(action) || (isLocked && CombinedActionExecutor.needsPermissionRedirect(service, action))) {
            if (isLocked && action !is Action.OpenCamera) {
                LockscreenActionActivity.start(service, action)
                return
            }
            launchExecutor(action)
            return
        }

        when (action) {
            is Action.ToggleFlashlight -> {
                val nextState = (service as? SidekickService)?.flashlightHandler?.toggleFlashlight()
                val msg = when (nextState) {
                    true -> service.getString(R.string.torch_status_on)
                    false -> service.getString(R.string.torch_status_off)
                    null -> service.getString(R.string.torch_status_unavailable)
                }
                QuickBallHud.show(service, action, customMessage = msg)
            }
            is Action.TurnOnFlashlight -> {
                val ok = (service as? SidekickService)?.flashlightHandler?.setTorch(true) == true
                QuickBallHud.show(
                    service,
                    action,
                    customMessage = service.getString(if (ok) R.string.torch_status_on else R.string.torch_status_unavailable),
                )
            }
            is Action.TurnOffFlashlight -> {
                val ok = (service as? SidekickService)?.flashlightHandler?.setTorch(false) == true
                QuickBallHud.show(
                    service,
                    action,
                    customMessage = service.getString(if (ok) R.string.torch_status_off else R.string.torch_status_unavailable),
                )
            }
            is Action.Back -> performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_BACK)
            is Action.Home -> performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_HOME)
            is Action.RecentApps -> performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_RECENTS)
            is Action.OpenNotifications -> performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            is Action.OpenQuickSettings -> performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            is Action.PowerDialog -> performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            is Action.LockScreen -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                } else {
                    QuickBallHud.show(service, action, customMessage = service.getString(R.string.action_requires_android_9))
                }
            }
            is Action.TakeScreenshot -> takeScreenshot(action, wasExpanded)
            is Action.SplitScreen -> {
                @Suppress("DEPRECATION")
                performGlobalActionWithHud(action, AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            }
            else -> launchExecutor(action)
        }
    }

    private fun launchExecutor(action: Action) {
        ensureActive()
        scope.launch {
            when (CombinedActionExecutor.execute(service, action)) {
                ExecutionOutcome.OK -> QuickBallHud.show(service, action)
                ExecutionOutcome.PERMISSION_REDIRECTED -> Unit
                ExecutionOutcome.UNAVAILABLE -> showUnavailableHud(action)
            }
        }
    }

    private fun takeScreenshot(action: Action.TakeScreenshot, wasExpanded: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            QuickBallHud.show(service, action, customMessage = service.getString(R.string.action_requires_android_9))
            return
        }
        cancelPending()
        QuickBallHud.dismiss()
        val hudToken = QuickBallHud.nextToken()
        val collapseDelay = if (wasExpanded) {
            val staggerItems = (settings.getQuickBallSlotCount() - 1).coerceAtLeast(0)
            COLLAPSE_BASE_DELAY_MS + staggerItems * COLLAPSE_STAGGER_MS + 80L
        } else {
            60L
        }
        val shotRunnable = Runnable {
            pendingScreenshotRunnable = null
            val taken = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            val hudRunnable = Runnable {
                pendingPostScreenshotHudRunnable = null
                if (taken) {
                    QuickBallHud.show(service, action, requiredToken = hudToken)
                } else {
                    showUnavailableHud(action, requiredToken = hudToken)
                }
            }
            pendingPostScreenshotHudRunnable = hudRunnable
            handler.postDelayed(hudRunnable, POST_SCREENSHOT_HUD_DELAY_MS)
        }
        pendingScreenshotRunnable = shotRunnable
        handler.postDelayed(shotRunnable, collapseDelay)
    }

    private fun performGlobalActionWithHud(action: Action, globalActionId: Int) {
        if (service.performGlobalAction(globalActionId)) {
            QuickBallHud.show(service, action)
        } else {
            showUnavailableHud(action)
        }
    }

    private fun showUnavailableHud(action: Action, requiredToken: Long? = null) {
        val label = runCatching { service.getString(action.title) }.getOrDefault("")
        val msg = if (label.isNotEmpty()) {
            service.getString(R.string.action_unavailable_format, label)
        } else {
            null
        }
        QuickBallHud.show(service, action, customMessage = msg, requiredToken = requiredToken)
    }

    private fun opensUi(action: Action): Boolean =
        action is Action.OpenApp ||
            action is Action.AIAssistant ||
            action is Action.OpenCamera ||
            action is Action.OpenVideoCamera
}
