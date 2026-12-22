package com.eva.designsystem.animation

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring.StiffnessMediumLow
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import com.eva.designsystem.utils.LocalSharedTransitionScopeProvider
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider

private val NormalSpring = spring(
    stiffness = StiffnessMediumLow,
    visibilityThreshold = Rect.VisibilityThreshold,
)

private const val MorphDurationMillis = 300

private val MorphKeyframes = keyframes<Float> {
    durationMillis = MorphDurationMillis
    0f at 0
    0.6f at MorphDurationMillis / 10
    0.8f at (MorphDurationMillis * 3) / 10
    1f at MorphDurationMillis
}

fun Modifier.sharedElementWrapper(
    key: Any,
    renderInOverlayDuringTransition: Boolean = true,
    zIndexInOverlay: Float = 0f,
    placeHolderSize: SharedTransitionScope.PlaceholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
    boundsTransform: BoundsTransform = BoundsTransform { _, _ -> NormalSpring },
    fromShape: PolygonShape = PolygonShape.rectangle(),
    toShape: PolygonShape = PolygonShape.rectangle(),
) = composed {
    val transitionScope = LocalSharedTransitionScopeProvider.current ?: return@composed Modifier
    val visibilityScope =
        LocalSharedTransitionVisibilityScopeProvider.current ?: return@composed Modifier

    val animatedProgress by visibilityScope.transition.animateFloat(
        transitionSpec = { MorphKeyframes },
        label = "Shared element clip morph",
    ) {
        when (it) {
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit, EnterExitState.PreEnter -> 1f
        }
    }

    val morph = remember(fromShape, toShape) {
        MorphPolygonShape(start = fromShape, end = toShape, progress = { animatedProgress })
    }

    with(transitionScope) {
        val state = rememberSharedContentState(key)

        Modifier.sharedElement(
            sharedContentState = state,
            animatedVisibilityScope = visibilityScope,
            renderInOverlayDuringTransition = renderInOverlayDuringTransition,
            zIndexInOverlay = zIndexInOverlay,
            placeholderSize = placeHolderSize,
            boundsTransform = boundsTransform,
            clipInOverlayDuringTransition = OverlayClip(morph),
        )
    }
}

fun Modifier.sharedBoundsWrapper(
    key: Any,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    renderInOverlayDuringTransition: Boolean = true,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
        ContentScale.FillWidth,
        Center,
    ),
    zIndexInOverlay: Float = 0f,
    placeHolderSize: SharedTransitionScope.PlaceholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
    boundsTransform: BoundsTransform = BoundsTransform { _, _ -> NormalSpring },
    fromShape: PolygonShape = PolygonShape.rectangle(),
    toShape: PolygonShape = PolygonShape.rectangle(),
) = composed {

    val transitionScope = LocalSharedTransitionScopeProvider.current ?: return@composed Modifier
    val visibilityScope =
        LocalSharedTransitionVisibilityScopeProvider.current ?: return@composed Modifier

    val animatedProgress by visibilityScope.transition.animateFloat(
        transitionSpec = { MorphKeyframes },
        label = "Shared element clip morph",
    ) {
        when (it) {
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit, EnterExitState.PreEnter -> 1f
        }
    }

    val morph = remember(fromShape, toShape) {
        MorphPolygonShape(start = fromShape, end = toShape, progress = { animatedProgress })
    }

    with(transitionScope) {
        val state = rememberSharedContentState(key)
        Modifier.sharedBounds(
            sharedContentState = state,
            animatedVisibilityScope = visibilityScope,
            exit = exit,
            enter = enter,
            boundsTransform = boundsTransform,
            renderInOverlayDuringTransition = renderInOverlayDuringTransition,
            zIndexInOverlay = zIndexInOverlay,
            placeholderSize = placeHolderSize,
            resizeMode = resizeMode,
            clipInOverlayDuringTransition = OverlayClip(morph),
        )
    }
}

@Composable
fun Modifier.sharedTransitionSkipChildSize(): Modifier {
    val transitionScope = LocalSharedTransitionScopeProvider.current ?: return this

    return with(transitionScope) {
        this@sharedTransitionSkipChildSize.skipToLookaheadSize()
    }
}

@Composable
fun Modifier.sharedTransitionSkipChildPosition(): Modifier {
    val transitionScope = LocalSharedTransitionScopeProvider.current ?: return this

    return with(transitionScope) {
        this@sharedTransitionSkipChildPosition
            .skipToLookaheadPosition()
    }
}


@Composable
fun Modifier.sharedTransitionRenderInOverlay(zIndexInOverlay: Float): Modifier {
    val transitionScope = LocalSharedTransitionScopeProvider.current ?: return this
    return with(transitionScope) {
        this@sharedTransitionRenderInOverlay
            .renderInSharedTransitionScopeOverlay(zIndexInOverlay = zIndexInOverlay)
    }
}
