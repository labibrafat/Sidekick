package com.labibrafat.sidekick.translation

import android.content.Context
import androidx.compose.runtime.mutableStateOf

object TranslationManager {
    val isTranslationModeEnabled = mutableStateOf(false)
    fun resolveKey(context: Context, res: Any?): String? = null
}
