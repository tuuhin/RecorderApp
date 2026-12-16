package com.eva.recordings.domain.models


sealed interface IncomingAudioFile {

    data class MediaStoreFile(val audioId: Long) : IncomingAudioFile
    data class Unindexed(val uri: String) : IncomingAudioFile
    data object Unavailable : IncomingAudioFile
}
