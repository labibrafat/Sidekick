// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.services.automation.executors

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.services.SidekickService
import com.labibrafat.sidekick.utils.HapticUtil
import com.labibrafat.sidekick.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CombinedActionExecutor {

    enum class ExecutionOutcome {
        OK,
        PERMISSION_REDIRECTED,
        UNAVAILABLE,
    }

    suspend fun execute(
        context: Context,
        action: Action,
    ): ExecutionOutcome =
        withContext(Dispatchers.Main) {
            when (action) {
                is Action.ToggleFlashlight -> toggleTorch()
                is Action.TurnOnFlashlight -> setTorch(true)
                is Action.TurnOffFlashlight -> setTorch(false)
                is Action.OpenApp -> openApp(context, action.packageName)
                is Action.OpenCamera -> openCamera(context)
                is Action.OpenVideoCamera -> openVideoCamera(context)
                is Action.AIAssistant -> openAssistant(context)
                is Action.HapticVibration -> {
                    HapticUtil.performCustomHaptic(context, 0.6f, explicitTrigger = true)
                    ExecutionOutcome.OK
                }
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
                else -> ExecutionOutcome.UNAVAILABLE
            }
        }

    fun needsPermissionRedirect(context: Context, action: Action): Boolean =
        when (action) {
            is Action.ToggleMute,
            is Action.ToggleDoNotDisturb,
            -> !PermissionUtils.hasNotificationPolicyAccess(context)
            is Action.ToggleVibrate -> {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val inDnd = nm != null && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
                inDnd && !PermissionUtils.hasNotificationPolicyAccess(context)
            }
            is Action.CycleSoundModes -> {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am != null &&
                    am.ringerMode != AudioManager.RINGER_MODE_NORMAL &&
                    am.ringerMode != AudioManager.RINGER_MODE_VIBRATE &&
                    !PermissionUtils.hasNotificationPolicyAccess(context)
            }
            is Action.TurnOnAutoBrightness,
            is Action.TurnOffAutoBrightness,
            is Action.ToggleAutoBrightness,
            -> !PermissionUtils.canWriteSystemSettings(context)
            else -> false
        }

    private fun openApp(context: Context, packageName: String): ExecutionOutcome {
        if (packageName.isBlank()) return ExecutionOutcome.UNAVAILABLE
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: run {
            val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
            val resolved = pm.queryIntentActivities(main, 0).firstOrNull()?.activityInfo ?: return ExecutionOutcome.UNAVAILABLE
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(resolved.packageName, resolved.name)
            }
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return if (runCatching { context.startActivity(launchIntent) }.isSuccess) {
            ExecutionOutcome.OK
        } else {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun openCamera(context: Context): ExecutionOutcome {
        val kg = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = kg?.isKeyguardLocked == true
        val actions = if (isLocked) {
            arrayOf(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE, MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        } else {
            arrayOf(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        }
        return launchFirstResolvingIntent(context, actions)
    }

    private fun openVideoCamera(context: Context): ExecutionOutcome =
        launchFirstResolvingIntent(context, arrayOf(MediaStore.INTENT_ACTION_VIDEO_CAMERA))

    private fun openAssistant(context: Context): ExecutionOutcome =
        launchFirstResolvingIntent(context, arrayOf(Intent.ACTION_ASSIST, Intent.ACTION_VOICE_COMMAND))

    private fun launchFirstResolvingIntent(context: Context, intentActions: Array<String>): ExecutionOutcome {
        for (actionName in intentActions) {
            val intent = Intent(actionName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return ExecutionOutcome.OK
            }
        }
        return ExecutionOutcome.UNAVAILABLE
    }

    private fun toggleTorch(): ExecutionOutcome {
        val toggled = SidekickService.instance?.flashlightHandler?.toggleFlashlight()
        return if (toggled != null) ExecutionOutcome.OK else ExecutionOutcome.UNAVAILABLE
    }

    private fun setTorch(on: Boolean): ExecutionOutcome {
        val ok = SidekickService.instance?.flashlightHandler?.setTorch(on) == true
        return if (ok) ExecutionOutcome.OK else ExecutionOutcome.UNAVAILABLE
    }

    private fun toggleMute(context: Context): ExecutionOutcome {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null && !nm.isNotificationPolicyAccessGranted) {
            PermissionUtils.openNotificationPolicySettings(context)
            return ExecutionOutcome.PERMISSION_REDIRECTED
        }
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome.UNAVAILABLE
        if (audioManager.isVolumeFixed) return ExecutionOutcome.UNAVAILABLE
        val nextMode =
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_SILENT
            }
        return try {
            audioManager.ringerMode = nextMode
            ExecutionOutcome.OK
        } catch (_: SecurityException) {
            PermissionUtils.openNotificationPolicySettings(context)
            ExecutionOutcome.PERMISSION_REDIRECTED
        } catch (_: Exception) {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun toggleDoNotDisturb(context: Context): ExecutionOutcome {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return ExecutionOutcome.UNAVAILABLE
        if (!nm.isNotificationPolicyAccessGranted) {
            PermissionUtils.openNotificationPolicySettings(context)
            return ExecutionOutcome.PERMISSION_REDIRECTED
        }
        val wasAll = nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
        val nextFilter =
            if (wasAll) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
        return try {
            nm.setInterruptionFilter(nextFilter)
            // On Android 15+, active OS Mode rules can override legacy global filter clearing.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM &&
                !wasAll &&
                nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            ) {
                ExecutionOutcome.UNAVAILABLE
            } else {
                ExecutionOutcome.OK
            }
        } catch (_: SecurityException) {
            PermissionUtils.openNotificationPolicySettings(context)
            ExecutionOutcome.PERMISSION_REDIRECTED
        } catch (_: Exception) {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun toggleVibrate(context: Context): ExecutionOutcome {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome.UNAVAILABLE
        if (audioManager.isVolumeFixed) return ExecutionOutcome.UNAVAILABLE
        val currentlyInDnd =
            nm != null && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        if (currentlyInDnd && !nm.isNotificationPolicyAccessGranted) {
            PermissionUtils.openNotificationPolicySettings(context)
            return ExecutionOutcome.PERMISSION_REDIRECTED
        }
        val nextMode =
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_VIBRATE
            }
        return try {
            audioManager.ringerMode = nextMode
            ExecutionOutcome.OK
        } catch (_: SecurityException) {
            PermissionUtils.openNotificationPolicySettings(context)
            ExecutionOutcome.PERMISSION_REDIRECTED
        } catch (_: Exception) {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun toggleMediaVolume(context: Context): ExecutionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome.UNAVAILABLE
        if (audioManager.isVolumeFixed) return ExecutionOutcome.UNAVAILABLE
        return if (runCatching {
                audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_TOGGLE_MUTE,
                    AudioManager.FLAG_SHOW_UI,
                )
            }.isSuccess
        ) {
            ExecutionOutcome.OK
        } else {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun cycleSoundModes(context: Context): ExecutionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome.UNAVAILABLE
        if (audioManager.isVolumeFixed) return ExecutionOutcome.UNAVAILABLE
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canSilent = nm?.isNotificationPolicyAccessGranted == true
        val nextMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE ->
                if (canSilent) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        return try {
            audioManager.ringerMode = nextMode
            ExecutionOutcome.OK
        } catch (_: SecurityException) {
            PermissionUtils.openNotificationPolicySettings(context)
            ExecutionOutcome.PERMISSION_REDIRECTED
        } catch (_: Exception) {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun setAutoBrightness(context: Context, enable: Boolean?): ExecutionOutcome {
        if (!PermissionUtils.canWriteSystemSettings(context)) {
            PermissionUtils.openWriteSettings(context)
            return ExecutionOutcome.PERMISSION_REDIRECTED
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
        return if (runCatching {
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, targetMode)
            }.getOrDefault(false)
        ) {
            ExecutionOutcome.OK
        } else {
            ExecutionOutcome.UNAVAILABLE
        }
    }

    private fun sendMediaKey(context: Context, keyCode: Int): ExecutionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome.UNAVAILABLE
        return if (runCatching {
                val now = SystemClock.uptimeMillis()
                audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
                audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            }.isSuccess
        ) {
            ExecutionOutcome.OK
        } else {
            ExecutionOutcome.UNAVAILABLE
        }
    }
}
