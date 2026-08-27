package com.agrispray.farmer

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object SettingsPrefs {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_THEME = "theme_mode"       // "light" | "dark" | "system"
    private const val KEY_FONT_SCALE = "font_scale"  // 0.85f | 1.0f | 1.15f

    fun getThemeMode(context: Context): String {
        return prefs(context).getString(KEY_THEME, "system") ?: "system"
    }

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME, mode).apply()
        applyThemeMode(mode)
    }

    fun applyThemeMode(mode: String) {
        val nightMode = when (mode) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    fun getFontScale(context: Context): Float {
        return prefs(context).getFloat(KEY_FONT_SCALE, 1.0f)
    }

    fun setFontScale(context: Context, scale: Float) {
        prefs(context).edit().putFloat(KEY_FONT_SCALE, scale).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
