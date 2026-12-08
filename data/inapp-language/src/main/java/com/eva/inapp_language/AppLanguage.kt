package com.eva.inapp_language

import java.util.Locale

data class AppLanguage(
    val tag: String,
    val nativeName: String,
) {

    fun matches(languageTag: String?): Boolean {
        if (languageTag == null) return false
        val appLocale = Locale.forLanguageTag(languageTag)
        val languageLocale = Locale.forLanguageTag(tag)
        val languageMatches = appLocale.language.equals(languageLocale.language, ignoreCase = true)
        val countryMatches = languageLocale.country.isEmpty() ||
            languageLocale.country.equals(appLocale.country, ignoreCase = true)
        return languageMatches && countryMatches
    }
}
