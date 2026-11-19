package com.labibrafat.sidekick.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.labibrafat.sidekick.core.MenuConnectorStyle
import com.labibrafat.sidekick.core.SidekickBallStyle
import com.labibrafat.sidekick.core.SidekickColorMode
import com.labibrafat.sidekick.core.SidekickPillStyle
import com.labibrafat.sidekick.data.SidekickAction
import com.labibrafat.sidekick.data.SidekickPreferences
import com.labibrafat.sidekick.service.SidekickService
import com.labibrafat.sidekick.ui.components.ActionPickerDialog
import com.labibrafat.sidekick.ui.components.BehaviorCard
import com.labibrafat.sidekick.ui.components.HeroDialPreview
import com.labibrafat.sidekick.ui.components.PillStyleSelector
import com.labibrafat.sidekick.ui.components.ShortcutsCard
import com.labibrafat.sidekick.ui.components.ThemingCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SidekickScreen(
    prefs: SidekickPreferences,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Live preferences state
    val isEnabled by prefs.enabledFlow.collectAsState()
    val slotActions by prefs.slotsFlow.collectAsState()

    var selectedPillStyle by remember {
        mutableStateOf(SidekickPillStyle.fromName(prefs.getPillStyle()))
    }
    var pillThickness by remember {
        mutableFloatStateOf(prefs.getPillThickness())
    }
    var themeMode by remember {
        mutableStateOf(SidekickColorMode.fromName(prefs.getThemeMode()))
    }
    var presetTheme by remember {
        mutableStateOf(prefs.getPresetTheme())
    }
    var ballStyle by remember {
        mutableStateOf(SidekickBallStyle.fromName(prefs.getBallStyle()))
    }
    var connectorStyle by remember {
        mutableStateOf(MenuConnectorStyle.fromName(prefs.getConnectorStyle()))
    }
    var connectorWidth by remember {
        mutableFloatStateOf(prefs.getConnectorWidth())
    }
    var idleAlpha by remember {
        mutableFloatStateOf(prefs.getIdleAlpha())
    }
    var isBorderEnabled by remember {
        mutableStateOf(prefs.isBorderEnabled())
    }

    var isFlickToSelect by remember {
        mutableStateOf(prefs.isFlickToSelect())
    }
    var holdToMoveMs by remember {
        mutableLongStateOf(prefs.getHoldToMoveDuration())
    }
    var isStickToEdge by remember {
        mutableStateOf(prefs.isStickToEdge())
    }
    var stashDelayMs by remember {
        mutableLongStateOf(prefs.getStashDelay())
    }
    var isHaptic by remember {
        mutableStateOf(prefs.isHaptic())
    }

    // Permission states
    var hasAccessibilityPermission by remember {
        mutableStateOf(checkAccessibilityPermission(context))
    }
    var hasOverlayPermission by remember {
        mutableStateOf(checkOverlayPermission(context))
    }

    // Recheck permissions on lifecycle resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccessibilityPermission = checkAccessibilityPermission(context)
                hasOverlayPermission = checkOverlayPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Active slot being edited in dialog
    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sidekick",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (isEnabled) "Active and floating at your edge" else "Assistive gestures standby",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Interactive Hero Preview Dial
            item {
                HeroDialPreview(
                    actions = slotActions,
                    accentColor = MaterialTheme.colorScheme.primary,
                )
            }

            // Master Activation & Permission Card
            item {
                MasterActivationCard(
                    isEnabled = isEnabled,
                    onEnabledChanged = { enabled ->
                        prefs.setEnabled(enabled)
                    },
                    hasAccessibility = hasAccessibilityPermission,
                    hasOverlay = hasOverlayPermission,
                    onGrantAccessibility = {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                    onGrantOverlay = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                )
            }

            // Shortcuts Configuration Card (Drag and Drop Reordering)
            item {
                ShortcutsCard(
                    actions = slotActions,
                    onReorder = { reordered ->
                        prefs.setSlotActions(reordered)
                    },
                    onActionClick = { index, _ ->
                        editingSlotIndex = index
                    },
                    onCountChange = { newCount ->
                        prefs.setSlotCount(newCount)
                    },
                )
            }

            // Pill Style Visual Carousel
            item {
                PillStyleSelector(
                    selectedStyle = selectedPillStyle,
                    onStyleSelected = { style ->
                        selectedPillStyle = style
                        prefs.setPillStyle(style.name)
                    },
                    pillThickness = pillThickness,
                    onPillThicknessChanged = { thickness ->
                        pillThickness = thickness
                        prefs.setPillThickness(thickness)
                    },
                )
            }

            // Appearance & Theming Card
            item {
                ThemingCard(
                    themeMode = themeMode,
                    onThemeModeChanged = { mode ->
                        themeMode = mode
                        prefs.setThemeMode(mode.name)
                    },
                    presetTheme = presetTheme,
                    onPresetThemeChanged = { preset ->
                        presetTheme = preset
                        prefs.setPresetTheme(preset)
                    },
                    ballStyle = ballStyle,
                    onBallStyleChanged = { style ->
                        ballStyle = style
                        prefs.setBallStyle(style.name)
                    },
                    connectorStyle = connectorStyle,
                    onConnectorStyleChanged = { style ->
                        connectorStyle = style
                        prefs.setConnectorStyle(style.name)
                    },
                    connectorWidth = connectorWidth,
                    onConnectorWidthChanged = { width ->
                        connectorWidth = width
                        prefs.setConnectorWidth(width)
                    },
                    idleAlpha = idleAlpha,
                    onIdleAlphaChanged = { alpha ->
                        idleAlpha = alpha
                        prefs.setIdleAlpha(alpha)
                    },
                    isBorderEnabled = isBorderEnabled,
                    onBorderEnabledChanged = { border ->
                        isBorderEnabled = border
                        prefs.setBorderEnabled(border)
                    },
                )
            }

            // Gestures & Interaction Card
            item {
                BehaviorCard(
                    isFlickToSelect = isFlickToSelect,
                    onFlickToSelectChanged = { flick ->
                        isFlickToSelect = flick
                        prefs.setFlickToSelect(flick)
                    },
                    holdToMoveMs = holdToMoveMs,
                    onHoldToMoveMsChanged = { ms ->
                        holdToMoveMs = ms
                        prefs.setHoldToMoveDuration(ms)
                    },
                    isStickToEdge = isStickToEdge,
                    onStickToEdgeChanged = { stick ->
                        isStickToEdge = stick
                        prefs.setStickToEdge(stick)
                    },
                    stashDelayMs = stashDelayMs,
                    onStashDelayMsChanged = { delay ->
                        stashDelayMs = delay
                        prefs.setStashDelay(delay)
                    },
                    isHaptic = isHaptic,
                    onHapticChanged = { haptic ->
                        isHaptic = haptic
                        prefs.setHaptic(haptic)
                    },
                )
            }

            // Footer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Sidekick • Standalone Edition",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Crafted by Labib Rafat",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }

    // Action Picker Bottom Sheet Dialog
    editingSlotIndex?.let { slotIndex ->
        ActionPickerDialog(
            slotIndex = slotIndex,
            onActionSelected = { selectedAction ->
                val currentActions = slotActions.toMutableList()
                if (slotIndex in currentActions.indices) {
                    currentActions[slotIndex] = selectedAction
                    prefs.setSlotActions(currentActions)
                }
            },
            onDismissRequest = {
                editingSlotIndex = null
            },
        )
    }
}

@Composable
private fun MasterActivationCard(
    isEnabled: Boolean,
    onEnabledChanged: (Boolean) -> Unit,
    hasAccessibility: Boolean,
    hasOverlay: Boolean,
    onGrantAccessibility: () -> Unit,
    onGrantOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allPermissionsGranted = hasAccessibility && hasOverlay

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled && allPermissionsGranted)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(
            1.dp,
            if (isEnabled && allPermissionsGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else Color.Transparent,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (isEnabled && allPermissionsGranted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Power",
                            tint = if (isEnabled && allPermissionsGranted) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Sidekick Service",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isEnabled && allPermissionsGranted) "Ready on screen edge"
                            else if (!allPermissionsGranted) "Permissions required before use"
                            else "Paused",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isEnabled && allPermissionsGranted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = isEnabled && allPermissionsGranted,
                    onCheckedChange = { desired ->
                        if (allPermissionsGranted) {
                            onEnabledChanged(desired)
                        } else {
                            onEnabledChanged(false)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    enabled = allPermissionsGranted,
                )
            }

            // Permission Warning Callout if needed
            AnimatedVisibility(visible = !allPermissionsGranted) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = "Warning",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Required Setup",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            // Accessibility Permission Item
                            PermissionItemRow(
                                title = "Accessibility Service",
                                description = "Enables system navigation shortcuts",
                                isGranted = hasAccessibility,
                                onGrant = onGrantAccessibility,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Overlay Permission Item
                            PermissionItemRow(
                                title = "Display Over Other Apps",
                                description = "Allows floating over apps and games",
                                isGranted = hasOverlay,
                                onGrant = onGrantOverlay,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemRow(
    title: String,
    description: String,
    isGranted: Boolean,
    onGrant: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isGranted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Granted",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Granted",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            FilledTonalButton(
                onClick = onGrant,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Grant",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

private fun checkAccessibilityPermission(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
    val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    return enabledServices.any {
        it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name.contains("SidekickService")
    }
}

private fun checkOverlayPermission(context: Context): Boolean {
    return Settings.canDrawOverlays(context)
}
