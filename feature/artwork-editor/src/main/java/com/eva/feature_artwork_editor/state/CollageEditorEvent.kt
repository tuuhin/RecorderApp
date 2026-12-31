package com.eva.feature_artwork_editor.state

import androidx.compose.ui.graphics.Color

internal sealed interface CollageEditorEvent {
    data class OnPhotosPicked(val uris: List<String>) : CollageEditorEvent
    data class OnSelectPhoto(val index: Int) : CollageEditorEvent
    data class OnTransformPhoto(val index: Int, val photo: ArtWorkCollageItem) : CollageEditorEvent
    data class OnMoveLayer(val fromIndex: Int, val toIndex: Int) : CollageEditorEvent
    data class OnRemoveLayer(val index: Int) : CollageEditorEvent
    data class OnSelectBackground(val background: Color) : CollageEditorEvent
    data class OnColorPicked(val color: Color) : CollageEditorEvent
    data object OnOpenColorPicker : CollageEditorEvent
    data object OnDismissColorPicker : CollageEditorEvent
}

internal sealed interface CollageEditorEffect {
    data object MaxPhotosExceeded : CollageEditorEffect
}
