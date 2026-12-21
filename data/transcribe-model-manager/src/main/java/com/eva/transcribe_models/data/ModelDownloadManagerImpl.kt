package com.eva.transcribe_models.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.eva.transcribe_models.domain.ArchiveExtractor
import com.eva.transcribe_models.domain.ModelDownloadManager
import com.eva.transcribe_models.domain.exceptions.ModelDownloadFailedException
import com.eva.transcribe_models.domain.models.ModelDownloadState
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelArchive
import com.eva.transcribe_models.domain.models.STTModelFile
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.onDownload
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import java.io.IOException
import kotlin.math.roundToInt
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.HashingSource
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.Path.Companion.toPath
import okio.blackholeSink
import okio.buffer

@OptIn(ExperimentalUuidApi::class)
internal class ModelDownloadManagerImpl(
    private val context: Context,
    private val httpClient: HttpClient,
    private val repository: STTModelsRepository,
    private val archiveExtractor: ArchiveExtractor,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ModelDownloadManager {

    private val fs = FileSystem.SYSTEM
    private val modelFolder by lazy { context.filesDir.toOkioPath().resolve(ModelConstants.MODEL_FILES_DIR) }
    private val cachePath by lazy { context.cacheDir.toOkioPath() }

    override suspend fun downloadAndSaveModel(
        modelId: String,
        onDownloadState: suspend (ModelDownloadState) -> Unit,
    ): Result<Boolean> {
        return try {
            Result.success(performDownload(modelId, onDownloadState))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "DOWNLOAD FAILED: $modelId", e)
            Result.failure(e)
        }
    }

    private suspend fun performDownload(
        modelId: String,
        onDownloadState: suspend (ModelDownloadState) -> Unit,
    ): Boolean {
        // fetches the model by model id from the db
        val modelResult = repository.readModelByLanguage(modelId).getOrThrow()

        // check the previous installation path
        val previousInstallation = modelResult.localModelURI
            ?.let(Uri::parse)
            ?.let { uri ->
                when (uri.scheme) {
                    "file" -> uri.path?.toPath()
                    null -> uri.toString().toPath()
                    else -> null
                }
            }
            ?.takeIf { it.parent == modelFolder }

        // check to ensure we don't have a wrong model uri
        if (modelResult.downloadURI.isBlank()) throw IllegalStateException("Invalid model download uri")

        // check the associated files
        val files = modelResult.files?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("Model has no files manifest")

        // check the hash for each files
        for ((name, _, checksum) in files) {
            currentCoroutineContext().ensureActive()
            if (!SHA256_REGEX.matches(checksum.trim().lowercase()))
                throw IllegalStateException("Invalid checksum for file: $name")
        }

        // install path
        val installationDirectory = modelFolder.resolve("${modelResult.modelId}_${Uuid.generateV7()}")
        val archive = modelResult.archive

        var installationStarted = false
        var markedDownloading = false
        var committed = false

        try {
            onDownloadState(ModelDownloadState.DownloadInitiated)
            Log.d(TAG, "STARTING DOWNLOAD: ${modelResult.modelId}")

            markedDownloading = true
            repository.updateSTTModel(modelResult.copy(state = STTModelState.DOWNLOADING)).getOrThrow()

            fs.createDirectories(modelFolder)
            fs.createDirectories(installationDirectory)
            installationStarted = true

            if (archive == null) {
                downloadFiles(modelResult, files, installationDirectory, onDownloadState)
            } else {
                downloadArchive(modelResult, archive, files, installationDirectory, onDownloadState)
            }

            onDownloadState(ModelDownloadState.ModelReadyToSave)

            val updatedModel = modelResult.copy(
                state = STTModelState.DOWNLOADED,
                localModelURI = Uri.Builder()
                    .scheme("file")
                    .path(installationDirectory.toString())
                    .build()
                    .toString(),
            )
            repository.updateSTTModel(updatedModel).getOrThrow()

            committed = true
            installationStarted = false
            markedDownloading = false
            Log.d(TAG, "MODEL INSTALLED SUCCESSFULLY: ${modelResult.modelId}")

            // remove the old installed file as we are done with everything
            withContext(NonCancellable) {
                previousInstallation
                    ?.takeIf { it != installationDirectory }
                    ?.let { deleteFileSafely(it) }
            }
            onDownloadState(ModelDownloadState.ModelSaved)
            return true
        } catch (e: Throwable) {
            withContext(NonCancellable) {
                if (committed) return@withContext
                // if installed started remove the installation dir
                if (installationStarted) deleteFileSafely(installationDirectory)

                if (!markedDownloading) return@withContext
                // restore the original state read on load
                runCatching { repository.updateSTTModel(modelResult) }
                    .onFailure { Log.e(TAG, "FAILED TO RESTORE MODEL STATE", it) }
            }
            throw e
        }
    }

    private suspend fun downloadFiles(
        model: STTModel,
        files: List<STTModelFile>,
        installationDirectory: Path,
        onDownloadState: suspend (ModelDownloadState) -> Unit,
    ) {
        val totalBytes = files.sumOf { it.sizeBytes }
        var blockStart = 0f
        var lastPercent = -1

        for ((name, sizeBytes, checksum) in files) {
            currentCoroutineContext().ensureActive()

            val outputPath = installationDirectory.resolve(name)
            outputPath.parent?.let(fs::createDirectories)

            val blockSize = if (totalBytes > 0L) sizeBytes.toFloat() / totalBytes
            else 1f / files.size

            downloadFile(model.downloadURI + name, outputPath) { fileFraction ->
                val overall = ((blockStart + fileFraction * blockSize) * 100f).roundToInt()
                if (overall != lastPercent) {
                    lastPercent = overall
                    onDownloadState(ModelDownloadState.DownloadProgress(overall.coerceIn(0, 100)))
                }
            }
            blockStart += blockSize

            onDownloadState(ModelDownloadState.FileVerification)
            verifyChecksum(outputPath, checksum, name)
        }
    }

    private suspend fun downloadArchive(
        model: STTModel,
        archive: STTModelArchive,
        files: List<STTModelFile>,
        installationDirectory: Path,
        onDownloadState: suspend (ModelDownloadState) -> Unit,
    ) {
        val archivePath = cachePath.resolve("model_${model.modelId}_${Uuid.generateV7()}.${archive.format}")

        try {
            downloadFile(model.downloadURI + archive.name, archivePath) { fraction ->
                val progress = (fraction * 100f).roundToInt()
                onDownloadState(ModelDownloadState.DownloadProgress(progress.coerceIn(0, 100)))
            }
            onDownloadState(ModelDownloadState.FileVerification)
            verifyChecksum(archivePath, archive.checksum, archive.name)

            val members = files.associate { it.name to it.name }
            archiveExtractor.extractMembers(archivePath, installationDirectory, members).getOrThrow()

            val installedBytes = files.sumOf { file ->
                fs.metadata(installationDirectory.resolve(file.name)).size ?: 0L
            }
            val allowedBytes = (files.sumOf { it.sizeBytes } * EXTRACTED_SIZE_MARGIN).toLong()
            if (installedBytes > allowedBytes) throw IOException("Extracted files exceed the allowed size something corrupted")

            files.forEach { file ->
                val outputPath = installationDirectory.resolve(file.name)
                verifyChecksum(outputPath, file.checksum, file.name)
            }
        } finally {
            withContext(NonCancellable) { deleteFileSafely(archivePath) }
        }
    }

    private suspend fun downloadFile(
        fileURL: String,
        outputFilePath: Path,
        onProgress: suspend (Float) -> Unit,
    ) = httpClient.prepareGet(fileURL) {
        // no caching
        header(HttpHeaders.CacheControl, "no-cache, no-store")
        header(HttpHeaders.Pragma, "no-cache")

        onDownload { readBytes, totalBytes ->
            val total = totalBytes ?: 0
            if (total > 0) onProgress(readBytes.toFloat() / total)
        }
    }.execute { response ->
        if (!response.status.isSuccess()) throw ModelDownloadFailedException()

        val total = response.contentLength() ?: -1L
        Log.d(TAG, "TOTAL DOWNLOAD SIZE: $total FOR ${outputFilePath.name}")

        val channel = response.bodyAsChannel()

        withContext(ioDispatcher) {
            fs.sink(outputFilePath).buffer().use { sink ->
                val buffer = ByteArray(DOWNLOAD_BUFFER_SIZE)
                while (!channel.isClosedForRead && isActive) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read < 0) break
                    if (read == 0) continue
                    sink.write(buffer, 0, read)
                }
            }
        }
        Log.d(TAG, "FILE SAVED SUCCESSFULLY AT $outputFilePath")
    }

    private suspend fun verifyChecksum(filePath: Path, expectedChecksum: String, fileName: String) {
        // calculate the checksum
        val checksum = calculateSha256Hash(filePath)
        // if same good otherwise throw verification failed
        if (checksum.equals(expectedChecksum, ignoreCase = true)) return
        throw IllegalStateException("File checksum verification failed: $fileName")
    }

    private suspend fun calculateSha256Hash(filePath: Path): String = withContext(defaultDispatcher) {
        fs.source(filePath).use { source ->
            HashingSource.sha256(source).use { hashingSource ->
                hashingSource.buffer().use { bufferedSource ->
                    bufferedSource.readAll(blackholeSink())
                }
                hashingSource.hash.hex()
            }
        }
    }

    private suspend fun deleteFileSafely(filePath: Path) {
        withContext(ioDispatcher) {
            try {
                if (!fs.exists(filePath)) return@withContext
                fs.deleteRecursively(filePath)
                Log.d(TAG, "FILE AT PATH :$filePath REMOVED SUCCESSFULLY")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "ERROR WHILE DELETING: $filePath", e)
            }
        }
    }

    companion object {
        private const val TAG = "ModelDownloadManager"
        private const val DOWNLOAD_BUFFER_SIZE = 32 * 1024

        // installed bytes are allowed to be slightly above the manifest sum
        private const val EXTRACTED_SIZE_MARGIN = 1.2f

        private val SHA256_REGEX = Regex("^[a-f0-9]{64}$")
    }
}
