package com.eva.designsystem.composables

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ListLoadingAnimation(
    isLoaded: Boolean,
    items: ImmutableList<T>,
    onDataReady: @Composable (ImmutableList<T>) -> Unit,
    onNoItems: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onLoading: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues.Zero,
    contentAlignment: Alignment = Alignment.Center,
    animationSpec: FiniteAnimationSpec<Float> = MaterialTheme.motionScheme.defaultEffectsSpec(),
) {

    val listInfoState by remember(isLoaded, items) {
        derivedStateOf {
            when {
                !isLoaded -> ListInformationState.LOADING
                items.isNotEmpty() -> ListInformationState.DATA
                else -> ListInformationState.EMPTY
            }
        }
    }

    Crossfade(
        targetState = listInfoState,
        animationSpec = animationSpec,
        label = "List loading cross-fade animation",
        modifier = modifier.padding(contentPadding),
    ) { state ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = contentAlignment,
        ) {
            when (state) {
                ListInformationState.LOADING -> onLoading?.invoke() ?: ContainedLoadingIndicator()
                ListInformationState.EMPTY -> onNoItems()
                ListInformationState.DATA -> onDataReady(items)
            }
        }
    }
}

private enum class ListInformationState {
    LOADING, EMPTY, DATA
}
