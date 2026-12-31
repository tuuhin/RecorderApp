package com.eva.feature_artwork_editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MAX_PHOTOS
import com.eva.feature_artwork_editor.state.ArtWorkCollageItem
import com.eva.feature_artwork_editor.state.ArtworkCollageConfig
import com.eva.feature_artwork_editor.state.CollageEditorEffect
import com.eva.feature_artwork_editor.state.CollageEditorEvent
import com.eva.feature_artwork_editor.state.CollageEditorState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
internal class CollageEditorViewModel @Inject constructor() : ViewModel() {

    private var nextPhotoId = 0L

    val uiState: StateFlow<CollageEditorState>
        field = MutableStateFlow(CollageEditorState())

    private val _effects = MutableSharedFlow<CollageEditorEffect>(extraBufferCapacity = 1)
    val effects: SharedFlow<CollageEditorEffect> = _effects.asSharedFlow()

    val currentConfig = uiState
        .map { state ->
            ArtworkCollageConfig(photos = state.photos, background = state.background)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = null,
        )

    fun onEvent(event: CollageEditorEvent) {
        when (event) {
            is CollageEditorEvent.OnPhotosPicked -> addPhotos(event.uris)
            is CollageEditorEvent.OnSelectPhoto -> selectPhoto(event.index)
            is CollageEditorEvent.OnTransformPhoto -> transformPhoto(event.index, event.photo)
            is CollageEditorEvent.OnMoveLayer -> moveLayer(event.fromIndex, event.toIndex)
            is CollageEditorEvent.OnRemoveLayer -> removeLayer(event.index)
            is CollageEditorEvent.OnSelectBackground -> uiState.update { state ->
                state.copy(background = event.background, isCustomBackground = false, showColorPicker = false)
            }

            is CollageEditorEvent.OnColorPicked -> uiState.update {
                it.copy(
                    background = event.color,
                    isCustomBackground = true,
                    showColorPicker = false,
                )
            }

            CollageEditorEvent.OnOpenColorPicker -> uiState.update {
                it.copy(showColorPicker = true)
            }

            CollageEditorEvent.OnDismissColorPicker -> uiState.update {
                it.copy(showColorPicker = false)
            }
        }
    }

    private fun addPhotos(uris: List<String>) {
        if (uris.isEmpty()) return
        var exceededLimit = false
        uiState.update { state ->
            val remaining = (ARTWORK_COLLAGE_MAX_PHOTOS - state.photos.size).coerceAtLeast(0)
            exceededLimit = uris.size > remaining
            val added = uris.take(remaining).mapIndexed { index, uri ->
                newPhoto(uri, state.photos.size + index)
            }
            if (added.isEmpty()) return@update state
            val photos = (state.photos + added).toImmutableList()
            state.copy(photos = photos, selectedPhotoIndex = photos.lastIndex)
        }
        if (exceededLimit) _effects.tryEmit(CollageEditorEffect.MaxPhotosExceeded)
    }

    private fun selectPhoto(index: Int) {
        uiState.update { state ->
            state.copy(selectedPhotoIndex = index.coerceIn(-1, state.photos.lastIndex))
        }
    }

    private fun transformPhoto(index: Int, photo: ArtWorkCollageItem) {
        uiState.update { state ->
            if (index !in state.photos.indices) return@update state
            val photos = state.photos.toMutableList().apply { set(index, photo) }.toImmutableList()
            state.copy(photos = photos)
        }
    }

    private fun moveLayer(fromIndex: Int, toIndex: Int) {
        uiState.update { state ->
            if (fromIndex !in state.photos.indices || toIndex !in state.photos.indices) {
                return@update state
            }
            val photos = state.photos.toMutableList().apply {
                add(toIndex, removeAt(fromIndex))
            }.toImmutableList()
            state.copy(photos = photos, selectedPhotoIndex = toIndex)
        }
    }

    private fun removeLayer(index: Int) {
        uiState.update { state ->
            if (index !in state.photos.indices) return@update state
            val photos = state.photos.filterIndexed { photoIndex, _ -> photoIndex != index }.toImmutableList()
            val selectedIndex = when {
                photos.isEmpty() -> -1
                index < state.selectedPhotoIndex -> state.selectedPhotoIndex - 1
                index == state.selectedPhotoIndex -> index.coerceAtMost(photos.lastIndex)
                else -> state.selectedPhotoIndex
            }
            state.copy(photos = photos, selectedPhotoIndex = selectedIndex)
        }
    }

    private fun newPhoto(uri: String, index: Int): ArtWorkCollageItem {
        val (offsetX, offsetY) = when (index) {
            1 -> 0.035f to -0.035f
            2 -> -0.035f to 0.035f
            3 -> 0.045f to 0.02f
            else -> 0f to 0f
        }
        return ArtWorkCollageItem(
            id = nextPhotoId++,
            uri = uri,
            centerX = 0.5f + offsetX,
            centerY = 0.5f + offsetY,
        )
    }
}
