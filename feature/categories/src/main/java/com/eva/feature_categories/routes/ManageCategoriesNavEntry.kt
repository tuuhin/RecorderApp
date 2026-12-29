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
import com.eva.feature_categories.manage_category.ManageCategoriesScreen
import com.eva.feature_categories.manage_category.ManageCategoryViewModel
import com.eva.navigation.NavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import javax.inject.Inject

internal class ManageCategoriesNavEntry @Inject constructor() : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) =
        entry<NavDestinations.ManageCategories> {
            val viewModel = hiltViewModel<ManageCategoryViewModel>()

            val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
            val categories by viewModel.categories.collectAsStateWithLifecycle()

            UiEventsHandler(eventsFlow = viewModel::uiEvent)

            CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current) {
                ManageCategoriesScreen(
                    isLoaded = isLoaded,
                    categories = categories,
                    onScreenEvent = viewModel::onScreenEvent,
                    onNavigateToCreateCategory = dropUnlessResumed { backStack.add(NavDestinations.CreateOrUpdateCategory()) },
                    onNavigateToEditCategory = { category ->
                        backStack.add(
                            NavDestinations.CreateOrUpdateCategory(
                                category.id,
                            ),
                        )
                    },
                    navigation = { BackArrow(backStack) },
                )
            }
        }
}
