package com.eva.inapp_language

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.core.content.getSystemService
import java.util.Locale

internal class AppLanguageReaderImpl(private val context: Context) : AppLanguageReader {

    private val _localeManager by lazy { context.getSystemService<LocaleManager>() }

    override val supportedLanguages: List<AppLanguage>
        get() = listOf(
            AppLanguage(tag = "en", nativeName = "English"),
            AppLanguage(tag = "bn", nativeName = "বাংলা"),
            AppLanguage(tag = "hi", nativeName = "हिन्दी"),
            AppLanguage(tag = "tr", nativeName = "Türkçe"),
            AppLanguage(tag = "es", nativeName = "Español"),
            AppLanguage(tag = "de", nativeName = "Deutsch"),
            AppLanguage(tag = "ru", nativeName = "Русский"),
            AppLanguage(tag = "fr", nativeName = "Français"),
            AppLanguage(tag = "uk", nativeName = "Українська"),
            AppLanguage(tag = "ko", nativeName = "한국어"),
            AppLanguage(tag = "ja", nativeName = "日本語"),
            AppLanguage(tag = "id", nativeName = "Bahasa Indonesia"),
            AppLanguage(tag = "vi", nativeName = "Tiếng Việt"),
            AppLanguage(tag = "ar", nativeName = "العربية"),
            AppLanguage(tag = "pt-BR", nativeName = "Português (Brasil)"),
            AppLanguage(tag = "pt-PT", nativeName = "Português (Portugal)"),
            AppLanguage(tag = "zh-CN", nativeName = "简体中文"),
            AppLanguage(tag = "zh-TW", nativeName = "繁體中文"),
            AppLanguage(tag = "it", nativeName = "Italiano"),
            AppLanguage(tag = "th", nativeName = "ไทย"),
        )

    override val appLocale: String?
        get() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
            val locales = _localeManager?.applicationLocales ?: return null
            return if (locales.isEmpty) null else locales[0].toLanguageTag()
        }

    override fun setAppLanguage(languageTag: String?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        _localeManager?.applicationLocales = languageTag
            ?.let { LocaleList(Locale.forLanguageTag(it)) }
            ?: LocaleList.getEmptyLocaleList()
    }
}
