package com.example.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String, val nativeLabel: String) {
    BENGALI("bn", "বাংলা"),
    ENGLISH("en", "English")
}

enum class AppThemeMode(val bengaliLabel: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    DARK("ডার্ক")
}

enum class AppColorTheme(val bengaliLabel: String, val swatchColor: Color) {
    EMERALD("পান্না সবুজ", EmeraldPrimary),
    OCEAN_BLUE("সমুদ্র নীল", OceanPrimary),
    INDIGO("ইন্ডিগো", IndigoPrimary),
    AMBER_SUNSET("সোনালি অ্যাম্বার", AmberSunsetPrimary),
    PLUM_VIOLET("প্লাম ভায়োলেট", PlumPrimary)
}

data class ThemeSettings(
    val mode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorTheme: AppColorTheme = AppColorTheme.EMERALD,
    val language: AppLanguage = AppLanguage.BENGALI
)

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    private fun loadSettings(): ThemeSettings {
        val modeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        val colorName = prefs.getString(KEY_COLOR_THEME, AppColorTheme.EMERALD.name)
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.BENGALI.name)
        val mode = AppThemeMode.entries.firstOrNull { it.name == modeName } ?: AppThemeMode.SYSTEM
        val color = AppColorTheme.entries.firstOrNull { it.name == colorName } ?: AppColorTheme.EMERALD
        val language = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.BENGALI
        return ThemeSettings(mode = mode, colorTheme = color, language = language)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(mode = mode)
    }

    fun setColorTheme(colorTheme: AppColorTheme) {
        prefs.edit().putString(KEY_COLOR_THEME, colorTheme.name).apply()
        _settings.value = _settings.value.copy(colorTheme = colorTheme)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    companion object {
        private const val PREFS_NAME = "behisabi_theme_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_COLOR_THEME = "color_theme"
        private const val KEY_LANGUAGE = "app_language"
    }
}
