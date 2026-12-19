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
import com.eva.feature_categories.create_category.CreateCategoryScreen
import com.eva.feature_categories.create_category.CreateCategoryViewModel
import com.eva.navigation.BackArrow
import com.eva.navigation.NavDestinationBuilder
import com.eva.navigation.NavRoutes
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import javax.inject.Inject

internal class CreateOrEditCategoryNavEntry @Inject constructor() : NavDestinationBuilder {

	override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
		entry<NavRoutes.CreateOrUpdateCategory> { route ->
			val viewModel = hiltViewModel<CreateCategoryViewModel, CreateCategoryViewModel.Factory>(
				creationCallback = { factory -> factory.create(route) },
			)

			UiEventsHandler(
				eventsFlow = viewModel::uiEvent,
				onNavigateBack = dropUnlessResumed { backStack.removeLastOrNull() }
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
