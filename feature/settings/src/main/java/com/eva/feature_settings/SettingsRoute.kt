package com.eva.feature_settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.eva.feature_settings.screen.AudioSettingsScreen
import com.eva.feature_settings.screen.AudioSettingsViewModel
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.viewmodel.AppLanguageViewModel
import com.eva.ui.R
import com.eva.ui.navigation.AppMetadataSubGraph
import com.eva.ui.navigation.NavRoutes
import com.eva.ui.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.ui.utils.UiEventsHandler
import kotlinx.coroutines.flow.merge

fun NavGraphBuilder.settingsRoute(controller: NavController) = composable<NavRoutes.AudioSettings> {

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
            appLanguages = appLanguageViewModel.languages,
            selectedLanguageTag = selectedLanguageTag,
            onLanguageSelected = appLanguageViewModel::onLanguageSelected,
            navigation = {
                if (controller.previousBackStackEntry?.destination?.route != null) {
                    IconButton(
                        onClick = dropUnlessResumed(block = controller::popBackStack),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_arrow),
                        )
                    }
                }
            },
        )
    }
}
