package com.eva.feature_player.artwork.state

import androidx.compose.runtime.Stable

@Stable
internal sealed interface ArtworkCropState {
    val isBusy: Boolean

    data object Idle : ArtworkCropState {
        override val isBusy: Boolean = false
    }

    data class Cropping(
        val sourceUri: String,
        val isProcessing: Boolean = false,
    ) : ArtworkCropState {
        override val isBusy: Boolean get() = isProcessing
    }
}
