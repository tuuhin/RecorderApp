package com.eva.recordings.domain.provider

import com.eva.recordings.domain.models.IncomingAudioFile

interface IncomingAudioResolver {

    suspend fun resolve(uri: String): IncomingAudioFile
}
