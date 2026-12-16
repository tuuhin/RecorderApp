package com.eva.feature_apperance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.eva.ui.navigation.BackArrow
import com.eva.ui.navigation.NavRoutes
import com.eva.ui.navigation.animatedComposable
import com.eva.ui.utils.LocalSharedTransitionVisibilityScopeProvider

fun NavGraphBuilder.appearanceSettingsRoute(controller: NavController) =
    animatedComposable<NavRoutes.AppearanceSettings> {

        val appearanceViewModel = hiltViewModel<AppearanceSettingsViewModel>()
        val appearanceSettings by appearanceViewModel.settings.collectAsStateWithLifecycle()

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            AppearanceSettingsScreen(
                settings = appearanceSettings,
                onEvent = appearanceViewModel::onEvent,
                navigation = { controller.BackArrow() },
            )
        }
    }
