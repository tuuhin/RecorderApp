package com.eva.feature_settings.viewmodel

import androidx.lifecycle.ViewModel
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.inapp_language.AppLanguage
import com.eva.inapp_language.AppLanguageReader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
internal class AppLanguageViewModel @Inject constructor(
    private val appLanguageReader: AppLanguageReader,
    private val analyticsManager: AnalyticsManager,
) : ViewModel() {

    val selectedLanguageTag: StateFlow<String?>
        field = MutableStateFlow(appLanguageReader.appLocale)

    val languages: ImmutableList<AppLanguage> = appLanguageReader.supportedLanguages
        .toImmutableList()

    fun onLanguageSelected(languageTag: String?) {
        // same language do nothing
        if (selectedLanguageTag.value == languageTag) return

        // update the language
        appLanguageReader.setAppLanguage(languageTag)
        selectedLanguageTag.update { languageTag }
        // send analytics
        analyticsManager.track(
            AnalyticsEvent.SettingsLanguageChanged,
            mapOf(AnalyticsProperty.Language to (languageTag ?: "system")),
        )
    }
}
