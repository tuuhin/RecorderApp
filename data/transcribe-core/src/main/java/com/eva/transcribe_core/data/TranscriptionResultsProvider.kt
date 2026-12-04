package com.eva.transcribe_core.data

import android.util.Log
import androidx.core.net.toFile
import androidx.core.net.toUri
import com.eva.transcribe_core.domain.AudioTranscriptor
import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import com.eva.transcribe_core.domain.models.TranscriptionError
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_core.domain.models.TranscriptionSegmentModel
import com.eva.transcribe_core.domain.transcription.TextPunctuator
import com.eva.transcribe_core.domain.transcription.TranscriptionEngine
import com.eva.transcribe_core.domain.transcription.VoiceDetector
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_models.domain.models.TranscriptionUtilIds
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_native.vad.AndroidVadSegment
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath

internal class TranscriptionResultsProvider(
    private val repository: STTModelsRepository,
    private val engine: TranscriptionEngine,
    private val voiceDetector: VoiceDetector,
    private val punctuator: TextPunctuator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val directoryResolver: (String) -> Path? = ::resolveFileDirectory,
) : AudioTranscriptor {

    private val fs: FileSystem = FileSystem.SYSTEM

    @Volatile
    private var initializedModelId: String? = null

    @Volatile
    private var isPunctuationEnabled = false

    override suspend fun setUp(modelId: String, sampleRate: Float): Result<Unit> {
        return runCatching {
            withContext(ioDispatcher) {
                try {
                    if (initializedModelId == modelId) {
                        Log.w(TAG, "MODEL $modelId IS ALREADY INITIALIZED, RESETTING")
                        engine.reset()
                        voiceDetector.reset()
                        return@withContext
                    }

                    // a different model replaces whatever is currently loaded
                    if (initializedModelId != null) releaseResources()

                    val model = repository.readModelByLanguage(modelId).getOrElse { err ->
                        Log.w(TAG, "CANNOT READ THE MODEL $modelId", err)
                        throw err
                    }

                    if (!model.isInstalled())
                        throw IllegalArgumentException("Model $modelId is not installed in the system")

                    if (!model.engine.equals(ZIP_FORMER_ENGINE, ignoreCase = true))
                        throw IllegalStateException("Unsupported transcription engine ${model.engine}")

                    val modelDirectory = model.localModelURI.asDirectoryOrNull()
                        ?: throw IllegalStateException("Model $modelId directory is absent")

                    val vadFile = resolveVadModel()
                        ?: throw IllegalStateException("VAD model is required for transcription")

                    engine.warmUp(modelDirectory).onFailure { error ->
                        Log.e(TAG, "FAILED TO WARM UP THE TRANSCRIPTION ENGINE", error)
                        throw error
                    }

                    if (!voiceDetector.setup(vadFile)) {
                        Log.e(TAG, "FAILED TO SETUP THE VOICE DETECTOR")
                        engine.close()
                        throw IllegalStateException("Failed to setup the voice detector")
                    }

                    isPunctuationEnabled = false
                    initializePunctuator()

                    // mark model is ready
                    initializedModelId = modelId
                    Log.i(TAG, "TRANSCRIPTION SETUP COMPLETED FOR MODEL $modelId")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e(TAG, "TRANSCRIPTION SETUP FAILED", e)
                    releaseResources()
                }
            }
        }
    }

    override fun transcribe(audioFrames: Flow<ShortArray>): Flow<TranscriptionResult> = channelFlow {
        // nothing is loaded, keep the flow alive without values
        if (initializedModelId == null) {
            trySend(TranscriptionResult.Idle)
            awaitCancellation()
        }

        // engine and vad are ready, the pipeline can start
        trySend(TranscriptionResult.Ready)

        // frames are buffered while completed segments are unlimited as engine is slower
        val frames = Channel<ShortArray>(Channel.BUFFERED)
        val segments = Channel<AndroidVadSegment>(Channel.UNLIMITED)

        // feed the vad and the frame buffer
        launch {
            try {
                audioFrames.collect { samples ->
                    voiceDetector.processFrame(samples)
                    frames.send(samples)
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "FAILED TO COLLECT THE AUDIO FRAMES", e)
            }
        }

        // completed speech segments from the vad
        launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                voiceDetector.vadSegments.collect(segments::send)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "FAILED TO FEED THE SEGMENTS TO THE ENGINE", e)
            }
        }

        launch {
            try {
                while (isActive) {
                    select {
                        // completed segments take priority over the buffered frames
                        segments.onReceive { segment ->
                            // drop the older frames
                            while (true) {
                                if (frames.tryReceive().isFailure) break
                            }

                            engine.reset()
                            val output = engine.processSegment(segment.samples.toPcmShorts())
                            engine.reset()
                            send(output.toCompletedResult(segment))
                        }

                        frames.onReceive { samples ->
                            send(engine.processSegment(samples).toRealtimeResult())
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "TRANSCRIPTION ENGINE LOOP FAILED", e)
                send(
                    TranscriptionResult.Failed(
                        error = TranscriptionError.TranscriptionFailed,
                        message = e.message,
                    ),
                )
            }
        }

        awaitClose {
            frames.close()
            segments.close()
            Log.d(TAG, "CLOSING THE TRANSCRIPTION FLOW")
        }
    }.flowOn(ioDispatcher).distinctUntilChanged()

    override fun close() = releaseResources()

    private fun TranscriptionEngineOutput.toRealtimeResult(): TranscriptionResult = when (this) {
        is TranscriptionEngineOutput.Failed -> TranscriptionResult.Failed(
            error = TranscriptionError.TranscriptionFailed,
            message = message,
        )

        is TranscriptionEngineOutput.Segment -> {
            val hypothesis = stripLanguageToken(text)
            if (hypothesis.isBlank()) TranscriptionResult.Listening
            else TranscriptionResult.Success(
                segment = TranscriptionSegmentModel(segmentId, hypothesis),
                isRealtime = true,
            )
        }
    }

    private suspend fun TranscriptionEngineOutput.toCompletedResult(segment: AndroidVadSegment): TranscriptionResult =
        when (this) {
            is TranscriptionEngineOutput.Failed -> TranscriptionResult.Failed(
                error = TranscriptionError.TranscriptionFailed,
                message = message,
            )

            is TranscriptionEngineOutput.Segment -> {
                val hypothesis = stripLanguageToken(text)
                if (hypothesis.isBlank()) TranscriptionResult.Listening
                else {
                    val punctuated = if (isPunctuationEnabled) {
                        punctuator.punctuate(hypothesis)?.takeIf { it.isNotBlank() }
                    } else null
                    TranscriptionResult.Success(
                        segment = TranscriptionSegmentModel(segmentId, punctuated ?: hypothesis),
                        isRealtime = false,
                        segmentDuration = segment.startSample..segment.endSample,
                    )
                }
            }
        }

    private fun stripLanguageToken(text: String): String {
        if (initializedModelId != HINDI_MODEL_ID) return text.trim()
        val trimmed = text.trimStart()
        val token = LANGUAGE_TOKENS.firstOrNull { trimmed.startsWith(it) } ?: return trimmed
        return trimmed.substring(token.length).trimStart()
    }

    private suspend fun resolveVadModel(): Path? = withContext(ioDispatcher) {
        val vadModel = repository.readModelByLanguage(TranscriptionUtilIds.VAD).getOrNull()
            ?: return@withContext null
        if (!vadModel.isInstalled()) return@withContext null

        val directory = vadModel.localModelURI.asDirectoryOrNull() ?: return@withContext null
        fs.listRecursively(directory)
            .filter { fs.metadataOrNull(it)?.isRegularFile == true }
            .firstOrNull { it.name == VAD_MODEL_FILE }
    }

    private suspend fun initializePunctuator() {
        val punctuation = repository.readModelByLanguage(TranscriptionUtilIds.PUNCTUATION)
            .getOrNull()
            ?: return
        if (!punctuation.isInstalled()) return

        val directory = punctuation.localModelURI.asDirectoryOrNull() ?: return
        val initialized = punctuator.initializeFromDirectory(directory.toString())

        if (!initialized) Log.w(TAG, "PUNCTUATION IS NOT AVAILABLE FOR THIS SESSION")
        isPunctuationEnabled = initialized
    }


    private fun releaseResources() {
        // close everything one by one
        try {
            engine.close()
            Log.i(TAG, "TRANSCRIPTION ENGINE CLOSED")
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO CLOSE TRANSCRIPTION ENGINE", e)
        }
        try {
            voiceDetector.close()
            Log.i(TAG, "VAD CLOSED")
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO CLOSE VAD", e)
        }
        try {
            punctuator.close()
            Log.i(TAG, "PUNCTUATOR CLOSED")
        } catch (e: Exception) {
            Log.e(TAG, "FAILED TO CLOSE PUNCTUATOR", e)
        }
        // reset the values
        initializedModelId = null
        isPunctuationEnabled = false
    }

    private fun STTModel.isInstalled(): Boolean =
        state == STTModelState.DOWNLOADED || state == STTModelState.UPDATE_AVAILABLE

    private fun FloatArray.toPcmShorts(): ShortArray = ShortArray(size) { index ->
        (this[index].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
    }

    private fun String?.asDirectoryOrNull(): Path? {
        if (isNullOrBlank()) return null
        val path = directoryResolver(this) ?: return null
        return path.takeIf { fs.exists(it) }
    }

    companion object {
        private const val ZIP_FORMER_ENGINE = "zipformer"
        private const val VAD_MODEL_FILE = "silero_vad.onnx"
        private const val HINDI_MODEL_ID = "zipformer-hi-indic-lekhan"

        private val LANGUAGE_TOKENS = listOf("<hi>", "<ta>", "<te>", "<ur>")
        private const val TAG = "TRANSCRIPTION_RESULTS_PROVIDER"

        private fun resolveFileDirectory(uri: String): Path? =
            runCatching { uri.toUri().toFile().toOkioPath() }.getOrNull()
    }
}
