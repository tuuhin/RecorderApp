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
import com.eva.feature_settings.screen.STTModelsManagerViewModel
import com.eva.feature_settings.screen.TranscriptionSettingsScreen
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class TranscriptionSettingsNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.TranscriptionSettings> {
            val sttModelsViewmodel = hiltViewModel<STTModelsManagerViewModel>()

            val modelsInfo by sttModelsViewmodel.modelsInfo.collectAsStateWithLifecycle()
            val legacyModelsInfo by sttModelsViewmodel.legacyModelsInfo.collectAsStateWithLifecycle()
            val addonsInfo by sttModelsViewmodel.addonsInfo.collectAsStateWithLifecycle()
            val transcriptionSettings by sttModelsViewmodel.transcriptionSettings.collectAsStateWithLifecycle()

            UiEventsHandler(eventsFlow = { sttModelsViewmodel.uiEvent })

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                TranscriptionSettingsScreen(
                    sttModels = modelsInfo,
                    legacyModels = legacyModelsInfo,
                    addons = addonsInfo,
                    transcriptionSettings = transcriptionSettings,
                    onEvent = sttModelsViewmodel::onEvent,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
