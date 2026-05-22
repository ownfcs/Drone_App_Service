package com.agrispray.farmer

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import java.util.Locale

object LanguageUtils {

    private const val PREF_NAME    = "language_pref"
    private const val KEY_LANGUAGE = "selected_language"

    fun saveLanguage(context: Context, languageCode: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, languageCode)
            .apply()
    }

    fun getSavedLanguage(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "en") ?: "en"
    }

    fun applySavedLanguage(context: Context): Context {
        val languageCode = getSavedLanguage(context)
        return applyLanguage(context, languageCode)
    }

    fun applyLanguage(context: Context, languageCode: String): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)

        return context.createConfigurationContext(config)
    }

    fun localizeDynamicText(text: String, languageCode: String): String {
        if (languageCode == "en") return text

        var localized = text

        val translations = mapOf(
            "hi" to mapOf(
                "drones" to "ड्रोन्स",
                "drone" to "ड्रोन",
                "service" to "सेवा",
                "services" to "सेवाएं",
                "farm" to "खेत",
                "mandal" to "मंडल",
                "village" to "गाँव",
                "district" to "ज़िला",
                "state" to "राज्य"
            ),
            "te" to mapOf(
                "drones" to "డ్రోన్స్",
                "drone" to "డ్రోన్",
                "service" to "సేవ",
                "services" to "సేవలు",
                "farm" to "పొలం",
                "mandal" to "మండలం",
                "village" to "గ్రామం",
                "district" to "జిల్లా",
                "state" to "రాష్ట్రం"
            ),
            "ta" to mapOf(
                "drones" to "ட்ரோன்கள்",
                "drone" to "ட்ரோன்",
                "service" to "சேவை",
                "services" to "சேவைகள்",
                "farm" to "நிலம்",
                "mandal" to "மண்டலம்",
                "village" to "கிராமம்",
                "district" to "மாவட்டம்",
                "state" to "மாநிலம்"
            ),
            "or" to mapOf(
                "drones" to "ଡ୍ରୋନ୍",
                "drone" to "ଡ୍ରୋନ୍",
                "service" to "ସେବା",
                "services" to "ସେବା",
                "farm" to "ଜମି",
                "mandal" to "ମଣ୍ଡଳ",
                "village" to "ଗ୍ରାମ",
                "district" to "ଜିଲ୍ଲା",
                "state" to "ରାଜ୍ୟ"
            )
        )

        val langMap = translations[languageCode] ?: return text

        langMap.forEach { (eng, loc) ->
            localized = localized.replace(Regex("(?i)\\b$eng\\b"), loc)
        }

        return localized
    }
}
