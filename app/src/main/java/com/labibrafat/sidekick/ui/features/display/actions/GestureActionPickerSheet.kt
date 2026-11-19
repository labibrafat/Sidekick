/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Gesture & Action Pickers
 * File: GestureActionPickerSheet.kt
 * Description: Bottom sheet displaying categorised actions for Quick Ball shortcuts and gestures.
 */

package com.labibrafat.sidekick.ui.features.display.actions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.domain.diy.Action
import com.labibrafat.sidekick.domain.diy.ActionRegistry
import com.labibrafat.sidekick.ui.components.CategoryExpandableSection
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.ui.core.sheets.EssentialsBottomSheet
import com.labibrafat.sidekick.ui.features.system.RemapActionItem
import com.labibrafat.sidekick.viewmodels.MainViewModel

@Composable
fun GestureActionPickerSheet(
    viewModel: MainViewModel,
    currentAction: Action?,
    onActionSelected: (Action?) -> Unit,
    onPickerClosed: () -> Unit,
) {
    var showPicker by remember { mutableStateOf(true) }

    LaunchedEffect(showPicker) {
        if (!showPicker) onPickerClosed()
    }
    if (!showPicker) return

    EssentialsBottomSheet(
        onDismissRequest = {
            showPicker = false
        },
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.duo_action_pick_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            RoundedCardContainer(spacing = 2.dp) {
                RemapActionItem(
                    title = stringResource(R.string.duo_action_none),
                    isSelected = currentAction == null,
                    onClick = {
                        onActionSelected(null)
                        showPicker = false
                    },
                    iconRes = R.drawable.rounded_do_not_disturb_on_24,
                )
            }

            val actionCategories = remember {
                ActionRegistry.getCategories()
            }

            var expandedActionCategory by remember {
                mutableStateOf<Int?>(
                    actionCategories.firstOrNull { category ->
                        category.actions.any { currentAction != null && it::class == currentAction::class }
                    }?.titleRes ?: actionCategories.firstOrNull()?.titleRes
                )
            }

            actionCategories.forEach { category ->
                CategoryExpandableSection(
                    title = stringResource(category.titleRes),
                    itemCount = category.actions.size,
                    isExpanded = expandedActionCategory == category.titleRes,
                    onToggleExpand = {
                        expandedActionCategory =
                            if (expandedActionCategory == category.titleRes) null else category.titleRes
                    },
                ) {
                    category.actions.forEach { action ->
                        val resolvedAction =
                            if (currentAction != null && currentAction::class == action::class) currentAction else action
                        val isSelected =
                            currentAction != null && currentAction::class == resolvedAction::class

                        RemapActionItem(
                            title = stringResource(resolvedAction.title),
                            iconRes = resolvedAction.icon,
                            isSelected = isSelected,
                            hasSettings = false,
                            onClick = {
                                onActionSelected(resolvedAction)
                                showPicker = false
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
