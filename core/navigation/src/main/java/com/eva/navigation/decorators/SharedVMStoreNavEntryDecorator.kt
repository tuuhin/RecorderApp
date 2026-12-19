package com.eva.navigation.decorators

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.eva.navigation.PlayerNavDestinations

/**
 * Provides each nav entry with its own [ViewModelStoreOwner] and, when the entry declares a parent
 * via [SharedVMStoreNavEntryDecorator.parentToCurrentChild], additionally provides the parent's owner
 * through [LocalSharedViewModelStoreOwner]. It replaces the navigation 2 pattern of sharing view
 * models through a parent navigation graph, which the player and the editor relied on.
 *
 * The store of a popped entry is cleared so re-entering a screen always starts with fresh state.
 */
class SharedVMStoreNavEntryDecorator(
    private val viewModelStoreProvider: ViewModelStoreProvider,
) : NavEntryDecorator<NavKey>(
    onPop = { key ->
        // clears both possible content key representations so the store is released on pop
        // no matter whether the entry keyed its store by the instance or its string form
        val storeKey: Any = (key as? PlayerNavDestinations.AudioPlayerRoute)?.parentKeyId() ?: key
        viewModelStoreProvider.clearKey(storeKey)
        viewModelStoreProvider.clearKey(storeKey.toString())
    },
    decorate = { entry ->
        val localContentKey = entry.contentKey
        val localOwner =
            rememberViewModelStoreOwner(
                localContentKey,
                viewModelStoreProvider,
                savedStateRegistryOwner = LocalSavedStateRegistryOwner.current,
            )

        val localValues: MutableList<ProvidedValue<*>> =
            mutableListOf(LocalViewModelStoreOwner provides localOwner)

        // if we have the key we use the parent content key as a store owner
        // as we set the clazzContent in as the same both are being shared
        val parentContentKey = entry.metadata[ParentKey]
        if (parentContentKey != null) {
            val parentOwner =
                rememberViewModelStoreOwner(
                    parentContentKey,
                    viewModelStoreProvider,
                    savedStateRegistryOwner = LocalSavedStateRegistryOwner.current,
                )
            localValues.add(LocalSharedViewModelStoreOwner provides parentOwner)
        }

        CompositionLocalProvider(values = localValues.toTypedArray()) {
            entry.Content()
        }
    },
) {
    companion object {
        fun parentToCurrentChild(key: Any) =
            metadata {
                put(ParentKey, key)
            }

        internal object ParentKey : NavMetadataKey<Any>
    }
}

/**
 * Returns a [SharedVMStoreNavEntryDecorator] that is remembered across recompositions.
 *
 * @param [viewModelStoreOwner] the owner which backs the per entry [androidx.lifecycle.ViewModelStore]s
 */
@Composable
fun rememberSharedVMStoreNavEntryDecorator(
    viewModelStoreOwner: ViewModelStoreOwner =
        checkNotNull(LocalViewModelStoreOwner.current) {
            "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
        },
): SharedVMStoreNavEntryDecorator {
    val viewModelStoreProvider = rememberViewModelStoreProvider(viewModelStoreOwner)
    return remember(viewModelStoreOwner) {
        SharedVMStoreNavEntryDecorator(viewModelStoreProvider)
    }
}
