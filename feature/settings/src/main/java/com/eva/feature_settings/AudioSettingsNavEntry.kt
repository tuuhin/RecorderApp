package com.eva.feature_settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.feature_settings.screen.AudioSettingsScreen
import com.eva.feature_settings.screen.AudioSettingsViewModel
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.viewmodel.AppLanguageViewModel
import com.eva.navigation.AppMetadataSubGraph
import com.eva.navigation.BackArrow
import com.eva.navigation.NavDestinationBuilder
import com.eva.navigation.NavRoutes
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import javax.inject.Inject
import kotlinx.coroutines.flow.merge

internal class AudioSettingsNavEntry @Inject constructor() : NavDestinationBuilder {

	override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
		entry<NavRoutes.AudioSettings> {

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
					onNavigateToTranscription = { backStack.add(NavRoutes.TranscriptionSettings) },
					onNavigateToSpeechEnhancement = { backStack.add(NavRoutes.SpeechEnhancementSettings) },
					onNavigateToAbout = { backStack.add(AppMetadataSubGraph.AboutRoute) },
					onNavigateToChangelog = { backStack.add(AppMetadataSubGraph.ChangelogRoute) },
					onNavigateToAppearance = { backStack.add(NavRoutes.AppearanceSettings) },
					appLanguages = appLanguageViewModel.languages,
					selectedLanguageTag = selectedLanguageTag,
					onLanguageSelected = appLanguageViewModel::onLanguageSelected,
					navigation = { BackArrow(backStack) },
				)
			}
		}
}
