package com.eva.feature_player.artwork.state

import androidx.compose.runtime.Stable
import com.eva.feature_artwork_editor.state.ArtworkThumbnail

@Stable
internal data class ArtworkUIState(
    val thumbnail: ArtworkThumbnail? = null,
    val isLoading: Boolean = false,
    val isApplying: Boolean = false,
    val errorMessage: String? = null,
) {
    val isBusy: Boolean
        get() = isLoading || isApplying
}
