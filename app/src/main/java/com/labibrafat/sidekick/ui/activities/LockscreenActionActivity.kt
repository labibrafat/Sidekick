// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.activities

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.domain.diy.ActionGsonAdapter
import com.labibrafat.sidekick.services.automation.executors.CombinedActionExecutor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// Services cannot dismiss keyguard directly, so lockscreen UI actions unlock through this activity.
class LockscreenActionActivity : ComponentActivity() {
    private var executionJob: Job? = null
    private var requestToken: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(targetIntent: Intent?) {
        val token = ++requestToken
        executionJob?.cancel()
        val action = targetIntent?.getStringExtra(EXTRA_ACTION_JSON)?.let { ActionGsonAdapter.fromJson(it) }
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        if (action == null || keyguardManager == null) {
            finish()
            return
        }

        if (!keyguardManager.isKeyguardLocked) {
            runAndFinish(action, token)
            return
        }

        keyguardManager.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    if (token == requestToken && !isFinishing) runAndFinish(action, token)
                }

                override fun onDismissCancelled() {
                    if (token == requestToken && !isFinishing) finish()
                }

                override fun onDismissError() {
                    if (token == requestToken && !isFinishing) finish()
                }
            },
        )
    }

    private fun runAndFinish(action: Action, token: Int) {
        executionJob?.cancel()
        executionJob = lifecycleScope.launch {
            val keyguardManager = getSystemService(KeyguardManager::class.java)
            withTimeoutOrNull(KEYGUARD_GONE_TIMEOUT_MS) {
                while (keyguardManager?.isKeyguardLocked == true) delay(KEYGUARD_POLL_MS)
            }
            if (token != requestToken || isFinishing) return@launch
            if (keyguardManager?.isKeyguardLocked != true) {
                CombinedActionExecutor.execute(this@LockscreenActionActivity, action)
            }
            finish()
        }
    }

    override fun finish() {
        executionJob?.cancel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            finishAndRemoveTask()
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            finishAndRemoveTask()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        private const val EXTRA_ACTION_JSON = "action_json"
        private const val KEYGUARD_GONE_TIMEOUT_MS = 1500L
        private const val KEYGUARD_POLL_MS = 50L

        fun start(
            context: Context,
            action: Action,
        ) {
            runCatching {
                context.startActivity(
                    Intent(context, LockscreenActionActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                                Intent.FLAG_ACTIVITY_NO_ANIMATION,
                        )
                        putExtra(EXTRA_ACTION_JSON, ActionGsonAdapter.toJson(action))
                    },
                )
            }
        }
    }
}
