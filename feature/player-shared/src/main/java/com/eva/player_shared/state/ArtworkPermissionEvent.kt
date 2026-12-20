package com.eva.player_shared.state

import androidx.activity.result.IntentSenderRequest
import com.eva.recordings.domain.models.AudioFileModel

sealed interface ArtworkPermissionEvent {

    data class RequestAccess(
        val audio: AudioFileModel,
        val intentSenderRequest: IntentSenderRequest? = null,
    ) : ArtworkPermissionEvent

}
