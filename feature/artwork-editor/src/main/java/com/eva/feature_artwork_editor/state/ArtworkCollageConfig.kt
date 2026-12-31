package com.eva.feature_artwork_editor.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

internal const val ARTWORK_COLLAGE_MAX_PHOTOS = 4
internal const val ARTWORK_COLLAGE_INITIAL_IMAGE_FIT = 0.72f
internal const val ARTWORK_COLLAGE_MIN_PHOTO_SCALE = 0.35f
internal const val ARTWORK_COLLAGE_MAX_PHOTO_SCALE = 2.2f

@Immutable
data class ArtworkCollageConfig(
    val photos: List<ArtWorkCollageItem>,
    val background: Color,
)

@Immutable
data class ArtWorkCollageItem(
    val id: Long,
    val uri: String,
    val scale: Float = 1f,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
)
