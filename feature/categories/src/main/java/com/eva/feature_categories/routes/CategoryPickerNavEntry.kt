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
import com.eva.feature_categories.category_picker.CategoryPickerScreen
import com.eva.feature_categories.category_picker.CategoryPickerViewModel
import com.eva.navigation.BackArrow
import com.eva.navigation.NavDestinationBuilder
import com.eva.navigation.NavRoutes
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler
import javax.inject.Inject

internal class CategoryPickerNavEntry @Inject constructor() : NavDestinationBuilder {

	override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
		entry<NavRoutes.SelectRecordingCategoryRoute> { route ->
			val viewModel = hiltViewModel<CategoryPickerViewModel, CategoryPickerViewModel.Factory>(
				creationCallback = { factory -> factory.create(route) },
			)

			UiEventsHandler(
				eventsFlow = viewModel::uiEvent,
				onNavigateBack = dropUnlessResumed { backStack.removeLastOrNull() }
			)

			val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
			val categories by viewModel.categories.collectAsStateWithLifecycle()
			val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

			CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
				CategoryPickerScreen(
					isLoaded = isLoaded,
					categories = categories,
					selectedCategory = selectedCategory,
					onEvent = viewModel::onEvent,
					onNavigateToCreateNew = dropUnlessResumed {
						backStack.add(NavRoutes.CreateOrUpdateCategory())
					},
					navigation = { BackArrow(backStack) },
				)
			}
		}
}
