package com.agrispray.dsp

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import java.util.Locale

open class BaseActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val lang = LanguageUtils.getSavedLanguage(newBase)
        val langContext = LanguageUtils.wrap(newBase, lang)

        val fontScale = SettingsPrefs.getFontScale(langContext)
        val config = Configuration(langContext.resources.configuration)
        config.fontScale = fontScale
        val scaledContext = langContext.createConfigurationContext(config)

        super.attachBaseContext(scaledContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        SettingsPrefs.applyThemeMode(SettingsPrefs.getThemeMode(this))
        super.onCreate(savedInstanceState)
        // Enable edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Ensure Locale is set for this instance as well
        applyLocale()
    }

    fun startActivityWithFade(intent: android.content.Intent, finishCurrent: Boolean = false) {
        startActivity(intent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        if (finishCurrent) finish()
    }

    private fun applyLocale() {
        val lang = LanguageUtils.getSavedLanguage(this)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
