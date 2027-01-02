package com.eva.billing.naivgation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.eva.navigation.ProFeature
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun <T> NavigateToProEventsHandler(
    eventsFlow: () -> Flow<NavigateToProEvent<T>>,
    onOpenProFeature: (T) -> Unit,
    onOpenFeatureExplainer: (ProFeature) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnOpenProFeature by rememberUpdatedState(onOpenProFeature)
    val currentOnOpenFeatureExplainer by rememberUpdatedState(onOpenFeatureExplainer)

    LaunchedEffect(key1 = lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            eventsFlow().collectLatest { event ->
                when (event) {
                    is NavigateToProEvent.OpenProFeature -> currentOnOpenProFeature(event.key)
                    is NavigateToProEvent.OpenFeatureExplainer -> currentOnOpenFeatureExplainer(event.feature)
                }
            }
        }
    }
}
