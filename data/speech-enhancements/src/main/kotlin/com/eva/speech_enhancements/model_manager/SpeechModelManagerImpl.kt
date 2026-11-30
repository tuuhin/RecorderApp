package com.eva.speech_enhancements.model_manager

import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import java.io.File

internal class SpeechModelManagerImpl(
    private val reader: SpeechModelReaderImpl,
    private val downloader: SpeechModelDownloaderImpl,
) : SpeechModelManager {

    override suspend fun modelInfo(): Result<SpeechEnhancerModelMetadata> = reader.modelInfo()

    override suspend fun status(): SpeechModelInstalledState = reader.status()

    override suspend fun modelPath(): Result<File> = reader.getModelPath()

    override suspend fun download(onProgress: suspend (Int) -> Unit): Result<Unit> =
        downloader.download(onProgress)

    override suspend fun delete(): Result<Unit> = reader.delete()
}