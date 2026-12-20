package com.eva.feature_player.artwork.state

import androidx.compose.runtime.Stable

@Stable
internal data class ArtworkUIState(
    val thumbnail: ArtworkThumbnail? = null,
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val errorMessage: String? = null,
    val cropState: ArtworkCropState = ArtworkCropState.Idle,
) {
    val isBusy: Boolean
        get() = isLoading || isUpdating || cropState.isBusy

    val isUpdatingOrBusy: Boolean
        get() = isUpdating || cropState.isBusy
}
