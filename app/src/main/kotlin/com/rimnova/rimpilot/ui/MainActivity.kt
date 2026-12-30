package com.rimnova.rimpilot.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.rimnova.rimpilot.rimPilot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RimPilotTheme {
                var settings by rememberSaveable { mutableStateOf(false) }
                if (settings) SettingsScreen(onBack = { settings = false })
                else HomeScreen(onSettings = { settings = true })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        rimPilot.refreshAccessibility()
    }
}
