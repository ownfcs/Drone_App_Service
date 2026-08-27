package com.agrispray.farmer

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

open class BaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        SettingsPrefs.applyThemeMode(SettingsPrefs.getThemeMode(this))
        super.onCreate(savedInstanceState)
    }

    override fun attachBaseContext(newBase: Context) {
        val languageContext = LanguageUtils.applySavedLanguage(newBase)

        val fontScale = SettingsPrefs.getFontScale(languageContext)
        val config = Configuration(languageContext.resources.configuration)
        config.fontScale = fontScale
        val scaledContext = languageContext.createConfigurationContext(config)

        super.attachBaseContext(scaledContext)
    }
}
