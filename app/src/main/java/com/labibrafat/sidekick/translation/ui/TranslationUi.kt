package com.labibrafat.sidekick.translation.ui

import androidx.compose.runtime.Composable

@Composable
fun TranslationMenuItems(
    title: Any? = null,
    description: Any? = null,
    options: Any? = null,
    onSelectKey: (String) -> Unit = {},
) {}

@Composable
fun TranslationBottomSheet(
    stringKey: String,
    onDismissRequest: () -> Unit,
) {}
