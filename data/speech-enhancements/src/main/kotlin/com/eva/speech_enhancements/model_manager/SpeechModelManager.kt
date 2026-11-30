package com.eva.speech_enhancements.model_manager

import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import java.io.File

interface SpeechModelManager {

    suspend fun modelInfo(): Result<SpeechEnhancerModelMetadata>

    suspend fun status(): SpeechModelInstalledState

    suspend fun modelPath(): Result<File>

    suspend fun download(onProgress: suspend (Int) -> Unit): Result<Unit>

    suspend fun delete(): Result<Unit>
}
