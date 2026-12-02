// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.core.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.ui.components.buttons.ListExpandToggleButton
import com.labibrafat.sidekick.ui.core.cards.PermissionCard
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.utils.HapticUtil

data class PermissionItem(
    val iconRes: Int,
    val title: Any, // Can be Int (Resource ID) or String
    val description: Any, // Can be Int or String
    val dependentFeatures: List<Any> = emptyList(), // List of Int or String
    val actionLabel: Any? = null, // Can be Int or String
    val action: (() -> Unit)? = null,
    val secondaryActionLabel: Any? = null, // Can be Int or String
    val secondaryAction: (() -> Unit)? = null,
    val isGranted: Boolean = false,
    val instructions: Any? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsBottomSheet(
    onDismissRequest: () -> Unit,
    featureTitle: Any, // Can be Int (Resource ID) or String
    permissions: List<PermissionItem>,
    onHelpClick: () -> Unit = {},
) {
    val view = LocalView.current
    var showGranted by remember { mutableStateOf(false) }

    val pendingPermissions = permissions.filter { !it.isGranted }
    val grantedPermissions = permissions.filter { it.isGranted }

    LaunchedEffect(pendingPermissions.isEmpty()) {
        if (pendingPermissions.isEmpty() && permissions.isNotEmpty()) {
            onDismissRequest()
        }
    }

    SidekickBottomSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.settings_section_permissions),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (pendingPermissions.isNotEmpty()) {
                RoundedCardContainer {
                    pendingPermissions.forEach { perm ->
                        PermissionCard(
                            iconRes = perm.iconRes,
                            title = perm.title,
                            dependentFeatures = perm.dependentFeatures,
                            actionLabel = perm.actionLabel ?: R.string.perm_action_enable,
                            isGranted = perm.isGranted,
                            onActionClick = { perm.action?.invoke() },
                            secondaryActionLabel = perm.secondaryActionLabel,
                            onSecondaryActionClick = { perm.secondaryAction?.invoke() },
                            instructions = perm.instructions,
                            description = perm.description,
                        )
                    }
                }
            }

            if (grantedPermissions.isNotEmpty()) {
                ListExpandToggleButton(
                    isExpanded = showGranted,
                    onToggle = {
                        HapticUtil.performUIHaptic(view)
                        showGranted = !showGranted
                    },
                    title = R.string.action_hide_granted,
                    description = R.string.action_show_granted,
                    expandedText = stringResource(R.string.action_hide_granted),
                    collapsedText = stringResource(R.string.action_show_granted),
                )

                AnimatedVisibility(
                    visible = showGranted,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    RoundedCardContainer {
                        grantedPermissions.forEach { perm ->
                            PermissionCard(
                                iconRes = perm.iconRes,
                                title = perm.title,
                                dependentFeatures = perm.dependentFeatures,
                                actionLabel = perm.actionLabel ?: R.string.perm_action_enable,
                                isGranted = perm.isGranted,
                                onActionClick = { perm.action?.invoke() },
                                secondaryActionLabel = perm.secondaryActionLabel,
                                onSecondaryActionClick = { perm.secondaryAction?.invoke() },
                                instructions = perm.instructions,
                                description = perm.description,
                            )
                        }
                    }
                }
            }
        }
    }
}
