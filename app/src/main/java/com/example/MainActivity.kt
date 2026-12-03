package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BeHisabiApp
import com.example.ui.BeHisabiViewModel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BeHisabiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as BeHisabiApplication
        setContent {
            val themeSettings by app.themePreferences.settings.collectAsStateWithLifecycle()
            val isDark = when (themeSettings.mode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            BeHisabiTheme(
                darkTheme = isDark,
                colorTheme = themeSettings.colorTheme,
                language = themeSettings.language
            ) {
                val vm: BeHisabiViewModel = viewModel(factory = BeHisabiViewModel.factory(app))
                BeHisabiApp(viewModel = vm)
            }
        }
    }
}
