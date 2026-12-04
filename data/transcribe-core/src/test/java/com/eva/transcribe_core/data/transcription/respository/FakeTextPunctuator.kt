package com.eva.transcribe_core.data.transcription.respository

import com.eva.transcribe_core.domain.transcription.TextPunctuator

class FakeTextPunctuator : TextPunctuator {

    var initialized = false
    var punctuateCalls = 0
    var result: String? = null

    override suspend fun initialize(modelPath: String, vocabPath: String?): Boolean {
        initialized = true
        return true
    }

    override suspend fun initializeFromDirectory(directory: String): Boolean {
        initialized = true
        return true
    }

    override suspend fun punctuate(text: String): String? {
        punctuateCalls++
        return result
    }

    override fun close() {
        initialized = false
    }
}
