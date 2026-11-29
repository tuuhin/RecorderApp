@file:androidx.annotation.OptIn(ExperimentalApi::class)

package com.eva.editor.data.transformer

import android.content.Context
import android.text.format.Formatter
import android.webkit.MimeTypeMap
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.Transformer
import com.eva.editor.BuildConfig
import com.eva.editor.domain.AudioConfigToActionList
import com.eva.editor.domain.AudioTransformer
import com.eva.editor.domain.TransformationProgress
import com.eva.editor.domain.exceptions.ExportFileException
import com.eva.editor.domain.exceptions.TransformRunningException
import com.eva.editor.domain.exceptions.TransformerInvalidException
import com.eva.editor.domain.exceptions.TransformerWrongMimeTypeException
import com.eva.recordings.domain.models.AudioFileModel
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

private const val TAG = "AUDIO_TRANSFORMER"

@UnstableApi
internal class AudioTransformerImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AudioTransformer {

    private var _transformer: Transformer? = null
    private var _transformerMime: String? = null

    private val _transformerDirectory: File
        get() = File(context.cacheDir, "transformers")
            .apply(File::mkdirs)

    private val _notSeekableFormats = arrayOf(
        MimeTypes.AUDIO_AMR,
        MimeTypes.AUDIO_AMR_NB,
        MimeTypes.AUDIO_AMR_WB,
        MimeTypes.AUDIO_MIDI,
        MimeTypes.AUDIO_EXOPLAYER_MIDI,
    )

    private val _mimeMap = MimeTypeMap.getSingleton()

    override val isTransformationRunning: StateFlow<Boolean>
        field = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val transformationProgress: Flow<TransformationProgress>
        get() = isTransformationRunning
            .flatMapLatest { isRunning -> _transformer?.transformerProgress(isRunning) ?: emptyFlow() }
            .catch { err -> Log.d(TAG, "ERROR IN PROGRESS ", err) }
            .onStart { emit(TransformationProgress.Idle) }
            .distinctUntilChanged()

    private fun prepareTransformer(outputMimeType: String) {
        if (_transformer != null) {
            Log.w(TAG, "TRANSFORMER SETUP WAS ALREADY PRESENT CANCELLING IT")
            _transformer?.cancel()
        }
        _transformer = Transformer.Builder(context)
            .setAudioMimeType(outputMimeType)
            .experimentalSetTrimOptimizationEnabled(true)
            .build()
        _transformerMime = outputMimeType
        Log.d(TAG, "PREPARED TRANSFORMER, OUTPUT MIME TYPE:$outputMimeType")
    }

    override suspend fun transformAudio(model: AudioFileModel, actions: AudioConfigToActionList): Result<File> {

        val isWav = model.mimeType.equals("audio/x-wav", ignoreCase = true) ||
            model.mimeType.equals("audio/wav", ignoreCase = true) ||
            model.mimeType.equals("audio/wave", ignoreCase = true)

        val isFlac = model.mimeType.equals(MimeTypes.AUDIO_FLAC, ignoreCase = true)
            || model.mimeType.equals("audio/x-flac", ignoreCase = true)

        if (isTransformationRunning.value) {
            Log.d(TAG, "TRANSFORMATION RUNNING CANNOT EDIT..")
            return Result.failure(TransformRunningException())
        }

        val outputMimetype = when {
            isWav || isFlac -> MimeTypes.AUDIO_RAW
            model.mimeType == MimeTypes.AUDIO_AMR_NB || model.mimeType == MimeTypes.AUDIO_AMR -> MimeTypes.AUDIO_AMR_NB
            model.mimeType == MimeTypes.AUDIO_AMR_WB -> MimeTypes.AUDIO_AMR_WB
            else -> MimeTypes.AUDIO_AAC
        }

        return try {
            // create transformer if missing or output mime is different
            if (_transformer == null || _transformerMime != outputMimetype)
                prepareTransformer(outputMimetype)

            isTransformationRunning.update { true }

            when {
                isFlac -> createFileAndTransformIntoTapProcessor(model, actions, "flac", ::FlacEncodeAudioProcessor)
                isWav -> createFileAndTransformIntoTapProcessor(model, actions, "wav", ::WavEncodeAudioProcessor)
                model.mimeType in _notSeekableFormats -> createFileAndTransformIntoAcc(model, actions)
                else -> createFileAndTransform(model, actions)
            }
        } catch (_: IllegalArgumentException) {
            Result.failure(TransformerWrongMimeTypeException())
        } catch (e: IllegalStateException) {
            e.printStackTrace()
            Result.failure(TransformRunningException())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            isTransformationRunning.update { false }
        }
    }

    override suspend fun removeTransformsFile(uri: String): Result<Boolean> {
        return withContext(ioDispatcher) {
            try {
                val file = uri.toUri().toFile()
                if (!file.exists())
                    return@withContext Result.failure(Exception("Wrong file provided"))
                if (file.parentFile != _transformerDirectory)
                    return@withContext Result.failure(Exception("Invalid file location"))
                val delete = file.delete()
                Log.d(TAG, "TEMP REMOVED :$delete")
                Result.success(delete)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                Result.failure(e)
            }
        }
    }

    private suspend fun createFileAndTransform(
        model: AudioFileModel,
        actions: AudioConfigToActionList,
    ): Result<File> {
        Log.d(TAG, "WORKING WITH A SEEKABLE FILE FORMAT")

        val transformer = _transformer ?: return Result.failure(TransformerInvalidException())

        return try {
            val file = withContext(ioDispatcher) {
                val extension = _mimeMap.getExtensionFromMimeType(model.mimeType)
                File.createTempFile("temp_", ".$extension", _transformerDirectory)
            }
            try {
                val composition = model.toComposition(actions)
                transformer.awaitResults(composition, file.path)
                if (file.exists() && BuildConfig.DEBUG) {
                    val fileSize = Formatter.formatFileSize(context, file.length())
                    Log.d(TAG, "FILE CREATED :NAME ${file.name} SIZE:$fileSize")
                }
                Result.success(file)
            } catch (e: CancellationException) {
                // delete the file as this export was canceled
                withContext(NonCancellable) { file.delete() }
                throw e
            } catch (e: ExportException) {
                // delete the file as this export failed
                withContext(NonCancellable) { file.delete() }
                Result.failure(e)
            }
        } catch (e: IOException) {
            Log.e(TAG, "FAILED TO CREATE TEMP FILE", e)
            Result.failure(ExportFileException())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }


    private suspend inline fun createFileAndTransformIntoTapProcessor(
        model: AudioFileModel,
        actions: AudioConfigToActionList,
        outputExtension: String,
        processorFactory: (File) -> AudioProcessor,
    ): Result<File> {

        val transformer = _transformer ?: return Result.failure(TransformerInvalidException())

        return try {
            val outputFile = withContext(ioDispatcher) {
                File.createTempFile("temp_", ".$outputExtension", _transformerDirectory)
            }
            val scratchFile = withContext(ioDispatcher) {
                File.createTempFile("tap_scratch_", ".mp4", context.cacheDir)
            }
            val processor = processorFactory(outputFile)

            try {
                val composition = model.toComposition(
                    actions = actions,
                    audioProcessors = listOf(processor),
                )
                transformer.awaitResults(composition, scratchFile.path)
                withContext(NonCancellable) { processor.reset() }

                if (outputFile.exists() && BuildConfig.DEBUG) {
                    val fileSize = Formatter.formatFileSize(context, outputFile.length())
                    Log.d(TAG, "FILE CREATED :NAME ${outputFile.name} SIZE:$fileSize")
                }

                Result.success(outputFile)
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    processor.reset()
                    outputFile.delete()
                }
                throw e
            } catch (e: ExportException) {
                withContext(NonCancellable) {
                    processor.reset()
                    outputFile.delete()
                }
                Result.failure(e)
            } finally {
                withContext(NonCancellable) {
                    if (scratchFile.exists()) scratchFile.delete()
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "FAILED TO CREATE TEMP FILES", e)
            Result.failure(ExportFileException())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    private suspend fun createFileAndTransformIntoAcc(
        model: AudioFileModel,
        actions: AudioConfigToActionList,
    ): Result<File> {
        Log.d(TAG, "WORKING WITH A NON SEEKABLE FILE")

        val transformer = _transformer ?: return Result.failure(TransformerInvalidException())

        val aacTransformer = transformer.buildUpon()
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .build()

        return try {
            val firstTransform = withContext(ioDispatcher) {
                val extension = _mimeMap.getExtensionFromMimeType(MimeTypes.AUDIO_AAC)
                File.createTempFile("first_conversion", ".$extension", context.cacheDir)
            }
            val finalFile = withContext(ioDispatcher) {
                val extension = _mimeMap.getExtensionFromMimeType(model.mimeType)
                File.createTempFile("final_conversion_", ".$extension", context.cacheDir)
            }
            try {
                // convert the file into acc
                val mediaItem = MediaItem.fromUri(model.fileUri)
                val firstConversion = aacTransformer.awaitResults(mediaItem, firstTransform.path)

                Log.d(TAG, "CONVERTED FILE TO ACC FORMAT")

                // prepare the composition
                val newModel = model.copy(fileUri = firstConversion)
                val composition = newModel.toComposition(actions = actions)

                // final transformation
                transformer.awaitResults(composition, finalFile.path)

                Log.d(TAG, "TRANSFORMATION COMPLETED")

                if (finalFile.exists() && BuildConfig.DEBUG) {
                    val fileSize = Formatter.formatFileSize(context, finalFile.length())
                    Log.d(TAG, "FILE CREATED :NAME ${finalFile.name} SIZE:$fileSize")
                }

                Result.success(finalFile)
            } catch (e: CancellationException) {
                // delete the file as this export was canceled
                withContext(NonCancellable) {
                    if (finalFile.exists()) finalFile.delete()
                }
                throw e
            } catch (e: ExportException) {
                e.printStackTrace()
                // delete the file as this export failed
                withContext(NonCancellable) {
                    if (finalFile.exists()) finalFile.delete()
                }
                Result.failure(e)
            } catch (e: Exception) {
                e.printStackTrace()
                Result.failure(e)
            } finally {
                // first transform should be deleted everytime
                withContext(NonCancellable) {
                    if (firstTransform.exists()) firstTransform.delete()
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "FAILED TO CREATE TEMP FILES", e)
            Result.failure(ExportFileException())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    override fun cleanUp() {
        _transformer?.cancel()
        _transformer?.removeAllListeners()
        _transformer = null
        _transformerMime = null
    }
}
