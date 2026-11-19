package com.labibrafat.sidekick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.labibrafat.sidekick.data.SidekickPreferences
import com.labibrafat.sidekick.ui.SidekickScreen
import com.labibrafat.sidekick.ui.theme.SidekickTheme

class MainActivity : ComponentActivity() {

    private val preferences by lazy { SidekickPreferences(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            SidekickTheme {
                SidekickScreen(prefs = preferences)
            }
        }
    }
}
