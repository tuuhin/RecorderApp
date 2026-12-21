package com.eva.audio_tagger.domain.provider

import java.io.File

fun interface AudioTagWriter {

    suspend fun writeAuthorTag(file: File, artistName: String?): Boolean
}
