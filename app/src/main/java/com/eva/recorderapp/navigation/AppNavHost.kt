package com.eva.recorderapp.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.eva.designsystem.utils.LocalSharedTransitionScopeProvider
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.navigation.NavDestinations
import com.eva.navigation.animations.Nav3SizeTransform
import com.eva.navigation.animations.nav3SlideInFromLeftAndFadeIn
import com.eva.navigation.animations.nav3SlideInFromRightAndFadeIn
import com.eva.navigation.animations.nav3SlideOutToLeftAndFadeOut
import com.eva.navigation.animations.nav3SlideOutToRightAndFadeOut
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.decorators.rememberSharedVMStoreNavEntryDecorator
import com.eva.navigation.scene.BottomSheetSceneStrategy

@Composable
fun AppNavHost(
    entryBuilders: Set<NavDestinationBuilder>,
    modifier: Modifier = Modifier,
    startStack: List<NavKey> = listOf(NavDestinations.VoiceRecorder),
    onSetBackStack: (NavBackStack<NavKey>) -> Unit = {},
) {
    val backStack = rememberNavBackStack(*startStack.toTypedArray())

    val sceneStrategy = remember {
        listOf(
            BottomSheetSceneStrategy<NavKey>(),
            DialogSceneStrategy(),
            SinglePaneSceneStrategy(),
        )
    }

    LaunchedEffect(backStack) {
        onSetBackStack(backStack)
    }

    val snackBarProvider = remember { SnackbarHostState() }

    SharedTransitionLayout {
        CompositionLocalProvider(
            LocalSnackBarProvider provides snackBarProvider,
            LocalSharedTransitionScopeProvider provides this,
        ) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                modifier = modifier,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberSharedVMStoreNavEntryDecorator(),
                ),
                sceneStrategies = sceneStrategy,
                sharedTransitionScope = this@SharedTransitionLayout,
                sizeTransform = Nav3SizeTransform,
                transitionSpec = { nav3SlideInFromRightAndFadeIn togetherWith nav3SlideOutToLeftAndFadeOut },
                popTransitionSpec = { nav3SlideInFromLeftAndFadeIn togetherWith nav3SlideOutToRightAndFadeOut },
                predictivePopTransitionSpec = { nav3SlideInFromLeftAndFadeIn togetherWith nav3SlideOutToRightAndFadeOut },
                entryProvider = entryProvider {
                    entryBuilders.forEach { builder ->
                        builder.apply { navEntry(backStack) }
                    }
                },
            )
        }
    }
}
