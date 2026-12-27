package com.eva.feature_settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_settings.screen.AudioSettingsScreen
import com.eva.feature_settings.screen.AudioSettingsViewModel
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.viewmodel.AppLanguageViewModel
import com.eva.navigation.AppMetadataNavDestinations
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject
import kotlinx.coroutines.flow.merge

internal class AudioSettingsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.AudioSettings> {
            val settingsViewModel = hiltViewModel<AudioSettingsViewModel>()
            val sttModelsViewmodel = hiltViewModel<STTModelsManagerViewModel>()
            val appLanguageViewModel = hiltViewModel<AppLanguageViewModel>()

            val audioSettings by settingsViewModel.audioSettings.collectAsStateWithLifecycle()
            val fileSettings by settingsViewModel.fileSettings.collectAsStateWithLifecycle()
            val storageData by settingsViewModel.storageData.collectAsStateWithLifecycle()
            val selectedLanguageTag by appLanguageViewModel.selectedLanguageTag.collectAsStateWithLifecycle()

            UiEventsHandler(
                eventsFlow = { merge(settingsViewModel.uiEvent, sttModelsViewmodel.uiEvent) },
            )

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                AudioSettingsScreen(
                    audioSettings = audioSettings,
                    fileSettings = fileSettings,
                    storageModel = storageData,
                    onAudioSettingsChange = settingsViewModel::onAudioEvent,
                    onFileSettingsChange = settingsViewModel::onFileEvent,
                    onNavigateToTranscription = { backStack.add(NavDestinations.TranscriptionSettings) },
                    onNavigateToSpeechEnhancement = { backStack.add(NavDestinations.SpeechEnhancementSettings) },
                    onNavigateToAbout = { backStack.add(AppMetadataNavDestinations.AboutRoute) },
                    onNavigateToChangelog = { backStack.add(AppMetadataNavDestinations.ChangelogRoute) },
                    onNavigateToAppearance = { backStack.add(NavDestinations.AppearanceSettings) },
                    appLanguages = appLanguageViewModel.languages,
                    selectedLanguageTag = selectedLanguageTag,
                    onLanguageSelected = appLanguageViewModel::onLanguageSelected,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
