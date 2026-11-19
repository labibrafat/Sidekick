package com.labibrafat.sidekick.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

class ActionTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val targetIntent = intent.getParcelableExtra<Intent>(EXTRA_TARGET_INTENT)
        if (targetIntent != null) {
            try {
                targetIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(targetIntent)
            } catch (_: Exception) {}
        }
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val EXTRA_TARGET_INTENT = "extra_target_intent"

        fun start(context: Context, targetIntent: Intent) {
            val intent = Intent(context, ActionTrampolineActivity::class.java).apply {
                putExtra(EXTRA_TARGET_INTENT, targetIntent)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            context.startActivity(intent)
        }
    }
}
