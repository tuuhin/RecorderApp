package com.eva.feature_categories.routes

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.eva.feature_categories.category_picker.CategoryPickerScreen
import com.eva.feature_categories.category_picker.CategoryPickerViewModel
import com.eva.navigation.BackArrow
import com.eva.navigation.NavRoutes
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.designsystem.utils.UiEventsHandler

fun NavGraphBuilder.categoryPickerRoute(controller: NavController) =
	animatedComposable<NavRoutes.SelectRecordingCategoryRoute> { entry ->

		val route = entry.toRoute<NavRoutes.SelectRecordingCategoryRoute>()
		val viewModel = hiltViewModel<CategoryPickerViewModel, CategoryPickerViewModel.Factory>(
			creationCallback = { factory -> factory.create(route) },
		)

		UiEventsHandler(
			eventsFlow = viewModel::uiEvent,
			onNavigateBack = dropUnlessResumed(block = controller::popBackStack)
		)

		val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
		val categories by viewModel.categories.collectAsStateWithLifecycle()
		val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

		CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
			CategoryPickerScreen(
				isLoaded = isLoaded,
				categories = categories,
				selectedCategory = selectedCategory,
				onEvent = viewModel::onEvent,
				onNavigateToCreateNew = dropUnlessResumed {
					controller.navigate(NavRoutes.CreateOrUpdateCategory())
				},
                navigation = { controller.BackArrow() },
			)
		}
	}
