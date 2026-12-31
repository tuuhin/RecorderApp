package com.eva.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface PlayerNavDestinations : NavKey {
    // we need the audio id to let deep links work
    @Serializable
    data class AudioPlayerRoute(
        @SerialName("audioId") val audioId: Long,
        @SerialName("actions") val appActionsEnabled: Boolean = false,
        @SerialName("uri") val mediaURI: String? = null,
    ) : PlayerNavDestinations

    // we are using the audio id to set up the player again so audio id
    // media uri is needed so the editor shares the same view model store as the player which launched it
    @Serializable
    data class AudioEditorRoute(
        @SerialName("audioId") val audioId: Long,
        @SerialName("uri") val mediaURI: String? = null,
    ) : PlayerNavDestinations

    // artwork collage loads the file model and applies artwork on its own route
    @Serializable
    data class ArtworkCollageRoute(
        @SerialName("audioId") val audioId: Long,
        @SerialName("uri") val mediaURI: String? = null,
    ) : PlayerNavDestinations

    // transcriptions are stored per recording so the audio id is enough
    @Serializable
    data class TranscriptionsRoute(
        @SerialName("audioId") val audioId: Long,
    ) : PlayerNavDestinations

    // A base simple player that can be plugged in via any media uri
    @Serializable
    data class SimplePlayerRoute(@SerialName("uri") val mediaURI: String) : PlayerNavDestinations
}
