package com.eva.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import kotlin.reflect.KType

private const val NavigationTransitionDurationMillis = 300
private val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

inline fun <reified T : Any> NavGraphBuilder.animatedComposable(
	typeMap: Map<KType, @JvmSuppressWildcards NavType<*>> = emptyMap(),
	deepLinks: List<NavDeepLink> = emptyList(),
	noinline sizeTransform: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> @JvmSuppressWildcards SizeTransform?)? = {
		SizeTransform(clip = false) { _, _ -> spring(stiffness = Spring.StiffnessMediumLow) }
	},
	noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable<T>(
	typeMap = typeMap,
	deepLinks = deepLinks,
	enterTransition = { slideInFromRightAndFadeIn },
	exitTransition = { slideOutToLeftAndFadeOut },
	popEnterTransition = { slideInFromLeftAndFadeIn },
	popExitTransition = { slideOutToRightAndFadeOut },
	sizeTransform = sizeTransform,
	content = content
)

val AnimatedContentTransitionScope<NavBackStackEntry>.slideInFromRightAndFadeIn: EnterTransition
	get() = slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedDecelerateEasing,
        ),
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedDecelerateEasing,
        ),
    )

val AnimatedContentTransitionScope<NavBackStackEntry>.slideOutToLeftAndFadeOut: ExitTransition
	get() = slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedAccelerateEasing,
        ),
        targetOffset = { it / 4 },
    ) + fadeOut(
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedAccelerateEasing,
        ),
    )

val AnimatedContentTransitionScope<NavBackStackEntry>.slideInFromLeftAndFadeIn: EnterTransition
	get() = slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedDecelerateEasing,
        ),
        initialOffset = { it / 4 },
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedDecelerateEasing,
        ),
    )

val AnimatedContentTransitionScope<NavBackStackEntry>.slideOutToRightAndFadeOut: ExitTransition
	get() = slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedAccelerateEasing,
        ),
    ) + fadeOut(
        animationSpec = tween(
            durationMillis = NavigationTransitionDurationMillis,
            easing = EmphasizedAccelerateEasing,
        ),
    )
