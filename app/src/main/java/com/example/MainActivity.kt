package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.data.PreferenceManager
import com.example.data.ThemeManager
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ThemeManager.init(this)
        setContent {
            val themeMode by ThemeManager.themeState.collectAsState()
            val isDark = when (themeMode) {
                PreferenceManager.AppThemeMode.CLARO -> false
                PreferenceManager.AppThemeMode.OBSCURO -> true
                PreferenceManager.AppThemeMode.SISTEMA -> isSystemInDarkTheme()
            }
            MyApplicationTheme(darkTheme = isDark) {
                MainScreen()
            }
        }
    }
}

