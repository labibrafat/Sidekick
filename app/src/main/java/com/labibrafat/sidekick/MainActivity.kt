package com.labibrafat.sidekick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.labibrafat.sidekick.ui.features.system.QuickBallSettingsUI
import com.labibrafat.sidekick.ui.features.system.QuickBallSubMenu
import com.labibrafat.sidekick.ui.theme.SidekickTheme
import com.labibrafat.sidekick.viewmodels.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            SidekickTheme {
                var activeSubMenu by remember { mutableStateOf<QuickBallSubMenu?>(null) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding(),
                ) {
                    QuickBallSettingsUI(
                        viewModel = viewModel,
                        activeSubMenu = activeSubMenu,
                        onSubMenuChange = { activeSubMenu = it },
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
