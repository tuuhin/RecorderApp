package com.eva.player_shared.artwork

import androidx.compose.runtime.Immutable

@Immutable
data class ArtworkCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)
