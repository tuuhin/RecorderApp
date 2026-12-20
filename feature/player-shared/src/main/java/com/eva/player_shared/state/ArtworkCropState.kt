package com.eva.player_shared.state

import android.net.Uri
import androidx.compose.runtime.Stable

@Stable
sealed interface ArtworkCropState {
    val isBusy: Boolean

    data object Idle : ArtworkCropState {
        override val isBusy: Boolean = false
    }

    data class Cropping(
        val sourceUri: Uri,
        val isProcessing: Boolean = false,
    ) : ArtworkCropState {
        override val isBusy: Boolean get() = isProcessing
    }
}
