package com.eva.transcribe_core.domain.transcription

internal interface TextPunctuator : AutoCloseable {

    suspend fun initialize(modelPath: String, vocabPath: String? = null): Boolean

    suspend fun initializeFromDirectory(directory: String): Boolean

    suspend fun punctuate(text: String): String?
}
