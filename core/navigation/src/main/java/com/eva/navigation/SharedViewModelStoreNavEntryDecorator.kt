package com.eva.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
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

/**
 * Returns a [SharedViewModelStoreNavEntryDecorator] that is remembered across recompositions.
 *
 * @param [viewModelStoreOwner] the owner which backs the per entry [androidx.lifecycle.ViewModelStore]s
 */
@Composable
fun rememberSharedViewModelStoreNavEntryDecorator(
	viewModelStoreOwner: ViewModelStoreOwner =
		checkNotNull(LocalViewModelStoreOwner.current) {
			"No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
		},
): SharedViewModelStoreNavEntryDecorator {
	val viewModelStoreProvider = rememberViewModelStoreProvider(viewModelStoreOwner)
	return remember(viewModelStoreOwner) {
		SharedViewModelStoreNavEntryDecorator(viewModelStoreProvider)
	}
}

/**
 * Provides each nav entry with its own [ViewModelStoreOwner] and, when the entry declares a parent
 * via [SharedViewModelStoreNavEntryDecorator.parent], additionally provides the parent's owner
 * through [LocalSharedViewModelStoreOwner]. It replaces the navigation 2 pattern of sharing view
 * models through a parent navigation graph, which the player and the editor relied on.
 *
 * The store of a popped entry is cleared so re-entering a screen always starts with fresh state.
 */
class SharedViewModelStoreNavEntryDecorator(
	private val viewModelStoreProvider: ViewModelStoreProvider,
) : NavEntryDecorator<NavKey>(
	onPop = { key ->
		// clears both possible content key representations so the store is released on pop
		// no matter whether the entry keyed its store by the instance or its string form
		val storeKey: Any = key.sharedPlayerStoreKeyOrNull() ?: key ?: Unit
		viewModelStoreProvider.clearKey(storeKey)
		viewModelStoreProvider.clearKey(storeKey.toString())
	},
	decorate = { entry ->
		val localContentKey = entry.contentKey
		val localOwner = rememberViewModelStoreOwner(
			localContentKey,
			viewModelStoreProvider,
			savedStateRegistryOwner = LocalSavedStateRegistryOwner.current,
		)

		val localValues: MutableList<ProvidedValue<*>> =
			mutableListOf(LocalViewModelStoreOwner provides localOwner)

		val parentContentKey = entry.metadata[ParentKey]
		if (parentContentKey != null) {
			val parentOwner = rememberViewModelStoreOwner(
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
		/**
		 * Marks this entry as a child of the entry owning [key] so both share one view model store.
		 */
		fun parent(key: Any) = metadata {
			put(ParentKey, key)
		}

		object ParentKey : NavMetadataKey<Any>
	}
}

/**
 * Canonical content key of the player's view model store. The editor references the same key so
 * both screens read identical waveform and metadata view models, like they did inside the player
 * navigation graph. The uri is part of the key because unindexed audio files all share the same
 * negative id.
 */
fun playerSharedStoreKey(audioId: Long, mediaURI: String?): String =
	"player/$audioId/${mediaURI.orEmpty()}"

fun PlayerSubGraph.AudioPlayerRoute.sharedStoreKey(): String = playerSharedStoreKey(audioId, mediaURI)

fun PlayerSubGraph.AudioEditorRoute.sharedStoreKey(): String = playerSharedStoreKey(audioId, mediaURI)

private fun Any?.sharedPlayerStoreKeyOrNull(): Any? =
	(this as? PlayerSubGraph.AudioPlayerRoute)?.sharedStoreKey()

/**
 * The [ViewModelStoreOwner] of the entry declared as parent in the metadata, or unset when the
 * entry has no parent.
 */
val LocalSharedViewModelStoreOwner =
	staticCompositionLocalOf<ViewModelStoreOwner> { error("No LocalSharedViewModelStoreOwner provided!") }
