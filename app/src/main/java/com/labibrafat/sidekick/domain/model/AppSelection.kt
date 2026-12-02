// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.domain.model

import androidx.annotation.Keep

@Keep
data class AppSelection(
    val packageName: String,
    val isEnabled: Boolean,
)
