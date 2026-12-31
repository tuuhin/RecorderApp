package com.eva.feature_artwork_editor.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
internal data class CollageEditorState(
    val photos: ImmutableList<ArtWorkCollageItem> = persistentListOf(),
    val selectedPhotoIndex: Int = -1,
    val background: Color = Color.Transparent,
    val isCustomBackground: Boolean = false,
    val showColorPicker: Boolean = false,
)
