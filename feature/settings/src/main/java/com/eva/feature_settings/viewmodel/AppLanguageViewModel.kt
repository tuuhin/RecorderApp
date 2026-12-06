package com.eva.feature_settings.viewmodel

import androidx.lifecycle.ViewModel
import com.eva.inapp_language.AppLanguage
import com.eva.inapp_language.AppLanguageReader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
internal class AppLanguageViewModel @Inject constructor(
    private val appLanguageReader: AppLanguageReader,
) : ViewModel() {

    private val _selectedLanguageTag = MutableStateFlow(appLanguageReader.appLocale)
    val selectedLanguageTag = _selectedLanguageTag.asStateFlow()

    val languages: ImmutableList<AppLanguage> = appLanguageReader.supportedLanguages
        .toImmutableList()

    fun onLanguageSelected(languageTag: String?) {
        if (_selectedLanguageTag.value == languageTag) return
        appLanguageReader.setAppLanguage(languageTag)
        _selectedLanguageTag.value = languageTag
    }
}
