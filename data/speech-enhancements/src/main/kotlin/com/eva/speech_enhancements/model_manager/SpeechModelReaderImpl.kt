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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    private val _lock = Mutex()
    private val validationCache = mutableMapOf<String, CachedValidation>()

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
        val fingerprints = mutableListOf<FileFingerprint>()
        for ((name, sizeBytes) in model.files) {
            val path = directory.resolve(name)
            if (!fs.exists(path)) return@withContext SpeechModelInstalledState.MISSING
            val metadata = fs.metadata(path)
            if (metadata.size != sizeBytes) return@withContext SpeechModelInstalledState.CORRUPTED
            fingerprints += FileFingerprint(
                name = name,
                sizeBytes = sizeBytes,
                lastModifiedMillis = metadata.lastModifiedAtMillis,
            )
        }
        val fingerprint = ModelFingerprint(
            modelRoot = modelRoot.toString(),
            files = fingerprints,
        )

        val cached = synchronized(_lock) { validationCache[model.id] }
        if (cached != null && cached.fingerprint == fingerprint) return@withContext cached.state

        val state = verifyChecksums(model, directory)
        // A re-download builds a fresh staging directory and moves it into place, so the installed
        // files always get new timestamps and never match a fingerprint cached before the download.
        _lock.withLock {
            validationCache[model.id] = CachedValidation(fingerprint, state)
        }
        return@withContext state
    }

    private suspend fun verifyChecksums(
        model: SpeechModelMetadata,
        directory: Path,
    ): SpeechModelInstalledState {
        for ((name, _, checksumSha256) in model.files) {
            val path = directory.resolve(name)
            if (!calculateSha256(path).equals(checksumSha256, ignoreCase = true))
                return SpeechModelInstalledState.CORRUPTED
        }
        return SpeechModelInstalledState.VALID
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
        } finally {
            _lock.withLock { validationCache.clear() }
        }
    }

    private data class CachedValidation(
        val fingerprint: ModelFingerprint,
        val state: SpeechModelInstalledState,
    )

    private data class ModelFingerprint(
        val modelRoot: String,
        val files: List<FileFingerprint>,
    )

    private data class FileFingerprint(
        val name: String,
        val sizeBytes: Long,
        val lastModifiedMillis: Long?,
    )

    companion object {
        private const val TAG = "SpeechModelReader"
        private const val MODEL_ROOT_DIR = "speech_enhancement_model"
    }
}
