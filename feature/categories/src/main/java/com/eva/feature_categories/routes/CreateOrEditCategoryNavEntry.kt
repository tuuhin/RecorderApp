package com.eva.feature_categories.routes

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import com.eva.feature_categories.create_category.CreateCategoryScreen
import com.eva.feature_categories.create_category.CreateCategoryViewModel
import com.eva.feature_categories.create_category.CreateCategoryViewmodelFactory
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class CreateOrEditCategoryNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.CreateOrUpdateCategory> { route ->
            val viewModel = hiltViewModel<CreateCategoryViewModel, CreateCategoryViewmodelFactory>(
                creationCallback = { factory -> factory.create(route.categoryId) },
            )

            UiEventsHandler(
                eventsFlow = viewModel::uiEvent,
                onNavigateBack = dropUnlessResumed { backStack.removeLastOrNull() },
            )

            val state by viewModel.createState.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                CreateCategoryScreen(
                    categoryId = route.categoryId ?: -1,
                    state = state,
                    onEvent = viewModel::onEvent,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
