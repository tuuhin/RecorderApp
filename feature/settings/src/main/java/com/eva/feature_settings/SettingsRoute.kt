package com.eva.feature_settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.eva.feature_settings.screen.AudioSettingsScreen
import com.eva.feature_settings.screen.AudioSettingsViewModel
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.viewmodel.AppLanguageViewModel
import com.eva.navigation.AppMetadataSubGraph
import com.eva.navigation.BackArrow
import com.eva.navigation.NavRoutes
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import kotlinx.coroutines.flow.merge

fun NavGraphBuilder.settingsRoute(controller: NavController) = animatedComposable<NavRoutes.AudioSettings> {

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

    CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
        AudioSettingsScreen(
            audioSettings = audioSettings,
            fileSettings = fileSettings,
            storageModel = storageData,
            onAudioSettingsChange = settingsViewModel::onAudioEvent,
            onFileSettingsChange = settingsViewModel::onFileEvent,
            onNavigateToTranscription = { controller.navigate(NavRoutes.TranscriptionSettings) },
            onNavigateToSpeechEnhancement = { controller.navigate(NavRoutes.SpeechEnhancementSettings) },
            onNavigateToAbout = { controller.navigate(AppMetadataSubGraph.AboutRoute) },
            onNavigateToChangelog = { controller.navigate(AppMetadataSubGraph.ChangelogRoute) },
            onNavigateToAppearance = { controller.navigate(NavRoutes.AppearanceSettings) },
            appLanguages = appLanguageViewModel.languages,
            selectedLanguageTag = selectedLanguageTag,
            onLanguageSelected = appLanguageViewModel::onLanguageSelected,
            navigation = { controller.BackArrow() },
        )
    }
}
