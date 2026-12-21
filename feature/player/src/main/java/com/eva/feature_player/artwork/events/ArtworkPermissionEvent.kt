package com.eva.feature_player.artwork.events

import androidx.activity.result.IntentSenderRequest
import com.eva.recordings.domain.models.AudioFileModel

internal sealed interface ArtworkPermissionEvent {

    data class RequestAccess(
        val audio: AudioFileModel,
        val intentSenderRequest: IntentSenderRequest? = null,
    ) : ArtworkPermissionEvent
}
