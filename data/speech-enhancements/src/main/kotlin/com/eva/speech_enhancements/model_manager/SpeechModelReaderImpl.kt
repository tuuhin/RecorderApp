package com.eva.speech_enhancements.model_manager

import android.content.Context
import android.util.Log
import com.eva.speech_enhancements.exception.SpeechModelMetadataMissingException
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.speech_enhancements.model_manager.data.SpeechModelManifestReader
import com.eva.speech_enhancements.model_manager.data.SpeechModelMetadata
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.HashingSource
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.blackholeSink
import okio.buffer

internal class SpeechModelReaderImpl(
    private val context: Context,
    private val manifestReader: SpeechModelManifestReader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    private val fs: FileSystem = FileSystem.SYSTEM

    val modelRoot: Path
        get() = context.filesDir.toOkioPath().resolve(MODEL_ROOT_DIR)

    suspend fun readAssetsModel(): SpeechModelMetadata? {
        return try {
            manifestReader.readActiveModel()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "FAILED TO DE SERIALIZE FROM ASSETS FILE ", e)
            null
        }
    }

    fun modelDirectory(model: SpeechModelMetadata): Path = modelRoot.resolve(model.id)

    suspend fun getModelPath(): Result<File> = runCatching {
        val model = readAssetsModel()
            ?: throw IllegalStateException("models.json is missing or invalid")
        if (status() != SpeechModelInstalledState.VALID) throw IllegalStateException("The model is not valid")
        modelDirectory(model).toFile()
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun modelInfo(): Result<SpeechEnhancerModelMetadata> = runCatching {
        val model = readAssetsModel() ?: throw SpeechModelMetadataMissingException()
        SpeechEnhancerModelMetadata(
            id = model.id,
            displayName = model.displayName,
            version = model.version,
            totalSizeBytes = model.files.sumOf { it.sizeBytes },
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun status(): SpeechModelInstalledState = withContext(ioDispatcher) {
        val model = readAssetsModel() ?: return@withContext SpeechModelInstalledState.MISSING
        if (model.files.isEmpty()) return@withContext SpeechModelInstalledState.MISSING

        val directory = modelDirectory(model)
        for ((name, sizeBytes, checksumSha256) in model.files) {
            val path = directory.resolve(name)
            if (!fs.exists(path)) return@withContext SpeechModelInstalledState.MISSING
            if (fs.metadata(path).size != sizeBytes) return@withContext SpeechModelInstalledState.CORRUPTED
            if (!calculateSha256(path).equals(checksumSha256, ignoreCase = true))
                return@withContext SpeechModelInstalledState.CORRUPTED
        }
        return@withContext SpeechModelInstalledState.VALID
    }

    private suspend fun calculateSha256(path: Path): String = withContext(Dispatchers.Default) {
        fs.source(path).use { source ->
            HashingSource.sha256(source).use { hashingSource ->
                hashingSource.buffer().use { buffered -> buffered.readAll(blackholeSink()) }
                hashingSource.hash.hex()
            }
        }
    }

    suspend fun delete(): Result<Unit> = withContext(ioDispatcher) {
        try {
            if (fs.exists(modelRoot)) fs.deleteRecursively(modelRoot)
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to delete the model directory", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "SpeechModelReader"
        private const val MODEL_ROOT_DIR = "speech_enhancement_model"
    }
}
