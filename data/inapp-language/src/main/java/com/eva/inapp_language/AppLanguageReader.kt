package com.eva.inapp_language

interface AppLanguageReader {

    val supportedLanguages: List<AppLanguage>

    val appLocale: String?

    fun setAppLanguage(languageTag: String?)
}
