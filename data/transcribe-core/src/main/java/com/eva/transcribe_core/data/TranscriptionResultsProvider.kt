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
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import com.eva.transcribe_native.vad.AndroidVadSegment
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath

@OptIn(ExperimentalAtomicApi::class)
internal class TranscriptionResultsProvider(
    private val repository: STTModelsRepository,
    private val engine: TranscriptionEngine,
    private val voiceDetector: VoiceDetector,
    private val punctuator: TextPunctuator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val directoryResolver: (String) -> Path? = ::resolveFileDirectory,
) : AudioTranscriptor {

    private val fs: FileSystem = FileSystem.SYSTEM

    private val _transcribeModelId = MutableStateFlow<String?>(null)

    @Volatile
    private var isPunctuationEnabled = false

    // bookkeeping so finish() can wait for the flushed segment to reach the engine output
    private val activePipelines = AtomicInt(0)
    private val forwardedSegments = AtomicInt(0)
    private val processedSegments = AtomicInt(0)

    override suspend fun setUp(modelId: String, sampleRate: Float): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            if (_transcribeModelId.value == modelId) {
                Log.w(TAG, "MODEL $modelId IS ALREADY INITIALIZED, RESETTING")
                engine.reset()
                voiceDetector.reset()
                return@runCatching
            }

            // a different model replaces whatever is currently loaded
            if (_transcribeModelId.value != null) releaseResources()

            val model = repository.readModelByLanguage(modelId).getOrThrow()

            if (!model.isInstalled()) throw IllegalStateException("Model $modelId is not installed in the system")

            if (!model.engine.equals(ZIP_FORMER_ENGINE, ignoreCase = true))
                throw IllegalStateException("Unsupported transcription engine ${model.engine}")

            val modelDirectory = model.localModelURI.asDirectoryOrNull()
                ?: throw IllegalStateException("Model $modelId directory is absent")

            if (!voiceDetector.setup())
                throw IllegalStateException("Failed to setup the bundled voice detector")

            engine.warmUp(modelDirectory).getOrThrow()

            isPunctuationEnabled = false
            initializePunctuator()

            _transcribeModelId.value = modelId
            Log.i(TAG, "TRANSCRIPTION SETUP COMPLETED FOR MODEL $modelId")
        }.onFailure { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "TRANSCRIPTION SETUP FAILED", error)
            releaseResources()
        }
    }

    override fun transcribe(audioFrames: Flow<ShortArray>): Flow<TranscriptionResult> {
        return _transcribeModelId.transformWhile { modelId ->
            // if model setup is missing we emit idle and keep waiting
            if (modelId == null) {
                emit(TranscriptionResult.Idle)
                true
            }
            // else send the frames to the pipeline and complete once it is done
            else {
                transcribePipeline(audioFrames).collect { emit(it) }
                false
            }
        }
            .flowOn(ioDispatcher)
            .distinctUntilChanged()
    }

    override suspend fun finish() {
        if (_transcribeModelId.value == null) {
            Log.d(TAG, "NO MODEL IS LOADED, SKIPPING FINISH")
            return
        }
        if (activePipelines.load() <= 0) {
            Log.d(TAG, "NO TRANSCRIPTION FLOW IS ACTIVE, SKIPPING FINISH")
            return
        }

        try {
            voiceDetector.flush()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "FAILED TO FLUSH THE VOICE DETECTOR", e)
            return
        }

        val drained = withTimeoutOrNull(2.seconds) {
            var lastForwarded = forwardedSegments.load()
            var lastProcessed = processedSegments.load()
            var stableSamples = 0
            while (stableSamples < 2) {
                delay(100.milliseconds)
                val forwarded = forwardedSegments.load()
                val processed = processedSegments.load()
                val isStable = forwarded == lastForwarded && processed == lastProcessed && processed >= forwarded
                stableSamples = if (isStable) stableSamples + 1 else 0
                lastForwarded = forwarded
                lastProcessed = processed
            }
            true
        }
        if (drained == null) Log.w(TAG, "TIMED OUT WAITING FOR THE TRAILING SEGMENT")
    }

    private fun transcribePipeline(audioFrames: Flow<ShortArray>): Flow<TranscriptionResult> = channelFlow {
        // engine and vad are ready, the pipeline can start
        trySend(TranscriptionResult.Ready)
        activePipelines.addAndFetch(1)

        // frames are buffered while completed segments are unlimited as engine is slower
        val frames = Channel<ShortArray>(Channel.BUFFERED)
        val segments = Channel<AndroidVadSegment>(Channel.UNLIMITED)
        val output = this

        suspend fun processCompletedSegment(segment: AndroidVadSegment) {
            // drop the older frames
            while (frames.tryReceive().isSuccess) {
                // draining the buffered frames
            }

            engine.reset()
            val result = engine.processSegment(segment.samples.toPcmShorts())
            engine.reset()
            send(result.toCompletedResult(segment))
            processedSegments.addAndFetch(1)
        }

        // completed speech segments from the vad
        val vadCollector = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                voiceDetector.vadSegments.collect { segment ->
                    segments.send(segment)
                    forwardedSegments.addAndFetch(1)
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "FAILED TO FEED THE SEGMENTS TO THE ENGINE", e)
            }
        }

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
            // end of input, flush the vad so the trailing segment is not lost
            try {
                voiceDetector.flush()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "FAILED TO FLUSH THE VOICE DETECTOR", e)
            }
            frames.close()
        }

        launch {
            try {
                var inputCompleted = false
                while (isActive && !inputCompleted) {
                    select {
                        // completed segments take priority over the buffered frames
                        segments.onReceive { segment -> processCompletedSegment(segment) }

                        frames.onReceiveCatching { result ->
                            val samples = result.getOrNull()
                            if (samples != null) {
                                // realtime results will not show transcription with punctuations
                                send(engine.processSegment(samples).toRealtimeResult())
                            } else {
                                // frames are over, drain the trailing segments and complete the flow
                                while (true) {
                                    val segment = withTimeoutOrNull(200.milliseconds) {
                                        segments.receiveCatching().getOrNull()
                                    } ?: break
                                    processCompletedSegment(segment)
                                }
                                vadCollector.cancel()
                                segments.close()
                                output.close()
                                inputCompleted = true
                            }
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
            vadCollector.cancel()
            activePipelines.addAndFetch(-1)
            Log.d(TAG, "CLOSING THE TRANSCRIPTION FLOW")
        }
    }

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
        if (_transcribeModelId.value != HINDI_MODEL_ID) return text.trim()
        return text
            .replace(angleBracketTokenRegex, " ")
            .replace(danglingLanguageTokenRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private suspend fun initializePunctuator() {
        val punctuation = repository.readModelByLanguage(PUNCTUATION_ADD_ON)
            .getOrNull()
            ?: return
        Log.d(TAG, "PUNCTUATOR CHECK $punctuation")
        if (!punctuation.isInstalled()) {
            Log.d(TAG, "PUNCTUATION PROVIDER IS NOT AVAILABLE")
            return
        }

        val directory = punctuation.localModelURI.asDirectoryOrNull() ?: return
        val initialized = punctuator.initializeFromDirectory(directory.toString())
        Log.d(TAG, "PUNCTUATOR SETUP SUCCESS :$initialized")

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
        _transcribeModelId.value = null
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
        private const val PUNCTUATION_ADD_ON = "punctuation"
        private const val HINDI_MODEL_ID = "zipformer-hi-indic-lekhan"

        // regex pattern for tokens
        private val angleBracketTokenRegex = Regex("<[^>]*>")
        private val danglingLanguageTokenRegex = Regex("[<|]?\\s*(?:hi|ta|te|ur)\\s*\\|?\\s*>", RegexOption.IGNORE_CASE)
        private val whitespaceRegex = Regex("\\s+")

        private const val TAG = "TRANSCRIPTION_RESULTS_PROVIDER"

        private fun resolveFileDirectory(uri: String): Path? =
            runCatching { uri.toUri().toFile().toOkioPath() }.getOrNull()
    }
}
