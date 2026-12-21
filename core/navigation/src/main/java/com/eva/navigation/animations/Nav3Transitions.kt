package com.eva.navigation.animations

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
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

private const val Nav3TransitionDurationMillis = 300
private val Nav3EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val Nav3EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/**
 * Same size behaviour the navigation 2 destinations used, applied to [androidx.navigation3.ui.NavDisplay].
 */
val Nav3SizeTransform = SizeTransform(clip = false) { _, _ -> spring(stiffness = Spring.StiffnessMediumLow) }

val AnimatedContentTransitionScope<Scene<NavKey>>.nav3SlideInFromRightAndFadeIn: EnterTransition
    get() = slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedDecelerateEasing,
        ),
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedDecelerateEasing,
        ),
    )

val AnimatedContentTransitionScope<Scene<NavKey>>.nav3SlideOutToLeftAndFadeOut: ExitTransition
    get() = slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.Start,
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedAccelerateEasing,
        ),
        targetOffset = { it / 4 },
    ) + fadeOut(
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedAccelerateEasing,
        ),
    )

val AnimatedContentTransitionScope<Scene<NavKey>>.nav3SlideInFromLeftAndFadeIn: EnterTransition
    get() = slideIntoContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedDecelerateEasing,
        ),
        initialOffset = { it / 4 },
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedDecelerateEasing,
        ),
    )

val AnimatedContentTransitionScope<Scene<NavKey>>.nav3SlideOutToRightAndFadeOut: ExitTransition
    get() = slideOutOfContainer(
        towards = AnimatedContentTransitionScope.SlideDirection.End,
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedAccelerateEasing,
        ),
    ) + fadeOut(
        animationSpec = tween(
            durationMillis = Nav3TransitionDurationMillis,
            easing = Nav3EmphasizedAccelerateEasing,
        ),
    )
