package com.eva.feature_simple_player

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.scene.BottomSheetSceneStrategy
import javax.inject.Inject

@OptIn(ExperimentalMaterial3Api::class)
internal class SimplePlayerSheetNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(
        backStack: NavBackStack<NavKey>,
    ) = entry<PlayerNavDestinations.SimplePlayerRoute>(
        metadata = BottomSheetSceneStrategy.bottomSheet(isSkipPartiallyExpanded = true),
    ) { route ->

        val viewModel = hiltViewModel<SimplePlayerViewModel, SimplePlayerViewModelFactory>(
            creationCallback = { factory -> factory.create(route.mediaURI) },
        )

        val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
        val trackData = viewModel.trackData.collectAsStateWithLifecycle()

        SimplePlayerSheetContent(
            trackData = { trackData.value },
            isPlaying = isPlaying,
            onEvent = viewModel::onEvent,
        )
    }
}
