package com.labibrafat.sidekick

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.labibrafat.sidekick.ui.core.cards.IconToggleItem
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.ui.core.pickers.SegmentedPicker
import com.labibrafat.sidekick.ui.core.sheets.AboutBottomSheet
import com.labibrafat.sidekick.ui.core.sheets.SidekickBottomSheet
import com.labibrafat.sidekick.ui.core.sheets.SIDEKICK_GITHUB_URL
import com.labibrafat.sidekick.ui.core.sheets.openExternalUrl
import com.labibrafat.sidekick.ui.features.system.QuickBallSettingsUI
import com.labibrafat.sidekick.ui.features.system.QuickBallSubMenu
import com.labibrafat.sidekick.ui.theme.SidekickTheme
import com.labibrafat.sidekick.utils.HapticUtil
import com.labibrafat.sidekick.viewmodels.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (viewModel.appThemeMode.value) {
                "LIGHT" -> false
                "DARK" -> true
                else -> systemDark
            }

            SidekickTheme(
                darkTheme = useDarkTheme,
                pitchBlackTheme = viewModel.isAppPitchBlack.value,
                dynamicColor = viewModel.isAppDynamicColor.value,
            ) {
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !useDarkTheme
                        controller.isAppearanceLightNavigationBars = !useDarkTheme
                    }
                }

                var activeSubMenu by rememberSaveable { mutableStateOf<QuickBallSubMenu?>(null) }
                var showThemeSheet by rememberSaveable { mutableStateOf(false) }
                var showAboutSheet by rememberSaveable { mutableStateOf(false) }

                if (showAboutSheet) {
                    AboutBottomSheet(
                        onDismissRequest = { showAboutSheet = false },
                    )
                }

                if (showThemeSheet) {
                    SidekickBottomSheet(
                        onDismissRequest = { showThemeSheet = false },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_theme_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )

                            RoundedCardContainer(containerColor = MaterialTheme.colorScheme.surfaceBright) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.app_theme_mode_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )

                                    val modes = listOf("SYSTEM", "LIGHT", "DARK")
                                    val systemLabel = stringResource(R.string.app_theme_system)
                                    val lightLabel = stringResource(R.string.app_theme_light)
                                    val darkLabel = stringResource(R.string.app_theme_dark)

                                    SegmentedPicker(
                                        items = modes,
                                        selectedItem = viewModel.appThemeMode.value,
                                        onItemSelected = { mode -> viewModel.setAppThemeMode(mode) },
                                        labelProvider = { mode ->
                                            when (mode) {
                                                "LIGHT" -> lightLabel
                                                "DARK" -> darkLabel
                                                else -> systemLabel
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    )

                                    IconToggleItem(
                                        title = stringResource(R.string.app_theme_dynamic_title),
                                        description = stringResource(R.string.app_theme_dynamic_desc),
                                        isChecked = viewModel.isAppDynamicColor.value,
                                        onCheckedChange = { viewModel.setAppDynamicColor(it) },
                                        iconRes = R.drawable.rounded_auto_awesome_24,
                                    )

                                    AnimatedVisibility(
                                        visible = useDarkTheme,
                                        enter = expandVertically(),
                                        exit = shrinkVertically(),
                                    ) {
                                        IconToggleItem(
                                            title = stringResource(R.string.app_theme_pitch_black_title),
                                            description = stringResource(R.string.app_theme_pitch_black_desc),
                                            isChecked = viewModel.isAppPitchBlack.value,
                                            onCheckedChange = { viewModel.setAppPitchBlack(it) },
                                            iconRes = R.drawable.rounded_dark_mode_24,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    // Persistent Top Navigation Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (activeSubMenu != null) {
                            IconButton(
                                onClick = {
                                    HapticUtil.performUIHaptic(view)
                                    activeSubMenu = null
                                },
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_arrow_back_24),
                                    contentDescription = stringResource(R.string.nav_back),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = stringResource(activeSubMenu!!.titleRes),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                openExternalUrl(view.context, SIDEKICK_GITHUB_URL)
                            },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_github_24),
                                contentDescription = stringResource(R.string.about_github_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                showAboutSheet = true
                            },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_info_24),
                                contentDescription = stringResource(R.string.about_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                HapticUtil.performUIHaptic(view)
                                showThemeSheet = true
                            },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_palette_24),
                                contentDescription = stringResource(R.string.app_theme_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    QuickBallSettingsUI(
                        viewModel = viewModel,
                        activeSubMenu = activeSubMenu,
                        onSubMenuChange = { activeSubMenu = it },
                        onOpenAbout = { showAboutSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}
