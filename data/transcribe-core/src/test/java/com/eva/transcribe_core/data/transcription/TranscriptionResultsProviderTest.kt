package com.eva.transcribe_core.data.transcription

import com.eva.transcribe_core.data.TranscriptionResultsProvider
import com.eva.transcribe_core.data.transcription.respository.FakeSTTModelsRepository
import com.eva.transcribe_core.data.transcription.respository.FakeTextPunctuator
import com.eva.transcribe_core.data.transcription.respository.FakeTranscriptionEngine
import com.eva.transcribe_core.data.transcription.respository.FakeVoiceDetector
import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import com.eva.transcribe_core.domain.models.TranscriptionError
import com.eva.transcribe_core.domain.models.TranscriptionResult
import com.eva.transcribe_core.domain.models.TranscriptionSegmentModel
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_native.vad.AndroidVadSegment
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toOkioPath
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class TranscriptionResultsProviderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val engine = FakeTranscriptionEngine()
    private val voiceDetector = FakeVoiceDetector()
    private val punctuator = FakeTextPunctuator()

    private val directories = mutableMapOf<String, File>()
    private val models = mutableMapOf<String, STTModel>()

    private lateinit var modelDirectory: File
    private lateinit var punctuationDirectory: File

    @Before
    fun setup() {
        modelDirectory = tempFolder.newFolder("en")
        punctuationDirectory = tempFolder.newFolder("punctuation")

        File(punctuationDirectory, "model.int8.onnx").writeText("stub")
        File(punctuationDirectory, "bpe.vocab").writeText("stub")

        directories[MODEL_URI] = modelDirectory
        directories[PUNCTUATION_URI] = punctuationDirectory

        models[MODEL_ID] = sttModel(
            modelId = MODEL_ID,
            uri = MODEL_URI,
            engine = "zipformer",
        )
    }

    @Test
    fun `given setup then transcribe emits ready first`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        val emissions = provider.collectResults(count = 1)

        assertEquals(listOf<TranscriptionResult>(TranscriptionResult.Ready), emissions)
    }

    @Test
    fun `given realtime hypothesis then success carries the engine text`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "hello"))
        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "hello world"))

        val results = provider.collectResults(
            frames = flowOf(ShortArray(8), ShortArray(8)),
            count = 3,
        )

        assertEquals(
            TranscriptionResult.Success(
                segment = TranscriptionSegmentModel(1L, "hello"),
                isRealtime = true,
            ),
            results[1],
        )
        assertEquals(
            TranscriptionResult.Success(
                segment = TranscriptionSegmentModel(1L, "hello world"),
                isRealtime = true,
            ),
            results[2],
        )
    }

    @Test
    fun `given new segment id then success carries the new text`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "hello world"))
        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 2L, text = "fresh"))

        val results = provider.collectResults(
            frames = flowOf(ShortArray(8), ShortArray(8)),
            count = 3,
        )

        val latest = assertIs<TranscriptionResult.Success>(results[2])
        assertEquals(2L, latest.segment.segmentId)
        assertEquals("fresh", latest.segment.text)
    }

    @Test
    fun `given blank hypothesis then result is listening`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "  "))

        val results = provider.collectResults(count = 2)

        assertEquals(TranscriptionResult.Listening, results[1])
    }

    @Test
    fun `given completed vad segment then result is non realtime with duration`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 4L, text = "completed text"))
        voiceDetector.enqueue(
            AndroidVadSegment(
                startSample = 1.seconds,
                endSample = 3.seconds,
                samples = floatArrayOf(0.5f, -0.5f),
            ),
        )

        val results = provider.collectResults(frames = emptyFlow(), count = 2)

        val result = assertIs<TranscriptionResult.Success>(results[1])
        assertFalse(result.isRealtime)
        assertEquals(TranscriptionSegmentModel(4L, "completed text"), result.segment)
        assertEquals(1.seconds..3.seconds, result.segmentDuration)
        assertEquals(2, engine.resetCount)
        assertTrue(engine.processedSamples.last().contentEquals(shortArrayOf(16383, -16383)))
    }

    @Test
    fun `given multiple queued vad segments then all are transcribed in order`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "first"))
        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 2L, text = "second"))
        voiceDetector.enqueue(AndroidVadSegment(Duration.ZERO, 1.seconds, floatArrayOf(0.25f)))
        voiceDetector.enqueue(AndroidVadSegment(1.seconds, 2.seconds, floatArrayOf(0.75f)))

        val results = provider.collectResults(frames = emptyFlow(), count = 3)

        val first = assertIs<TranscriptionResult.Success>(results[1])
        val second = assertIs<TranscriptionResult.Success>(results[2])
        assertEquals("first", first.segment.text)
        assertEquals("second", second.segment.text)
        assertEquals(4, engine.resetCount)
        assertEquals(2, engine.processedSamples.size)
    }

    @Test
    fun `given provider is not set up then transcribe keeps waiting after idle`() = runTest {
        val provider = createProvider()

        val results = mutableListOf<TranscriptionResult>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            provider.transcribe(flowOf(ShortArray(8))).collect { results += it }
        }

        advanceUntilIdle()

        assertEquals(listOf<TranscriptionResult>(TranscriptionResult.Idle), results)
        assertTrue(job.isActive)

        job.cancel()
    }

    @Test
    fun `given finite frames then transcribe completes after emitting the trailing vad segment`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        // both outputs are the same so the assertion does not depend on frame/segment ordering
        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 9L, text = "trailing text"))
        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 9L, text = "trailing text"))
        voiceDetector.enqueueOnFlush(
            AndroidVadSegment(startSample = Duration.ZERO, endSample = 1.seconds, samples = floatArrayOf(0f)),
        )

        val results = provider.transcribe(flowOf(ShortArray(8))).toList()

        // toList returning means the flow completed after the input ended
        assertEquals(TranscriptionResult.Ready, results.first())
        val completed = results
            .filterIsInstance<TranscriptionResult.Success>()
            .filterNot { it.isRealtime }
        assertEquals(1, completed.size)
        assertEquals(TranscriptionSegmentModel(9L, "trailing text"), completed.single().segment)
        assertEquals(Duration.ZERO..1.seconds, completed.single().segmentDuration)
        assertEquals(1, voiceDetector.flushCount)
    }

    @Test
    fun `given active transcription when finish then the flushed segment is emitted`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 5L, text = "flushed text"))
        voiceDetector.enqueueOnFlush(
            AndroidVadSegment(startSample = 2.seconds, endSample = 4.seconds, samples = floatArrayOf(0f)),
        )

        val results = mutableListOf<TranscriptionResult>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            provider.transcribe(flow { awaitCancellation() }).collect { results += it }
        }

        provider.finish()

        job.cancel()

        val flushed = assertIs<TranscriptionResult.Success>(
            results.last { it is TranscriptionResult.Success },
        )
        assertFalse(flushed.isRealtime)
        assertEquals(TranscriptionSegmentModel(5L, "flushed text"), flushed.segment)
        assertEquals(2.seconds..4.seconds, flushed.segmentDuration)
        assertEquals(1, voiceDetector.flushCount)
    }

    @Test
    fun `given punctuation model absent then completed text stays raw`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "hello world"))
        voiceDetector.enqueue(AndroidVadSegment(Duration.ZERO, 1.seconds, floatArrayOf(0f)))

        val results = provider.collectResults(frames = emptyFlow(), count = 2)

        val result = assertIs<TranscriptionResult.Success>(results[1])
        assertEquals("hello world", result.segment.text)
        assertEquals(0, punctuator.punctuateCalls)
        assertFalse(punctuator.initialized)
    }

    @Test
    fun `given punctuation model present then completed text is punctuated`() = runTest {
        models[PUNCTUATION_ADD_ON] = sttModel(
            modelId = PUNCTUATION_ADD_ON,
            uri = PUNCTUATION_URI,
            engine = "punctuation",
        )
        punctuator.result = "Hello, world."

        val provider = createProvider()
        setupProvider(provider)

        assertTrue(punctuator.initialized)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "hello world"))
        voiceDetector.enqueue(AndroidVadSegment(Duration.ZERO, 1.seconds, floatArrayOf(0f)))

        val results = provider.collectResults(frames = emptyFlow(), count = 2)

        val result = assertIs<TranscriptionResult.Success>(results[1])
        assertEquals("Hello, world.", result.segment.text)
        assertEquals(1, punctuator.punctuateCalls)
    }

    @Test
    fun `given realtime hypothesis then punctuation is not applied`() = runTest {
        models[PUNCTUATION_ADD_ON] = sttModel(
            modelId = PUNCTUATION_ADD_ON,
            uri = PUNCTUATION_URI,
            engine = "punctuation",
        )
        punctuator.result = "Hello, world."

        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "hello world"))

        val results = provider.collectResults(count = 2)

        val result = assertIs<TranscriptionResult.Success>(results[1])
        assertEquals("hello world", result.segment.text)
        assertEquals(0, punctuator.punctuateCalls)
    }

    @Test
    fun `given hindi model then language token is stripped from text`() = runTest {
        models[HINDI_MODEL_ID] = sttModel(
            modelId = HINDI_MODEL_ID,
            uri = MODEL_URI,
            engine = "zipformer",
        )

        val provider = createProvider()
        setupProvider(provider, modelId = HINDI_MODEL_ID)

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 1L, text = "<hi> नमस्ते"))
        val realtime = provider.collectResults(count = 2)
        assertEquals(
            "नमस्ते",
            assertIs<TranscriptionResult.Success>(realtime[1]).segment.text,
        )

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 2L, text = "<hi>"))
        assertEquals(TranscriptionResult.Listening, provider.collectResults(count = 2)[1])

        engine.enqueue(TranscriptionEngineOutput.Segment(segmentId = 2L, text = "<ta> வணக்கம்"))
        voiceDetector.enqueue(AndroidVadSegment(Duration.ZERO, 1.seconds, floatArrayOf(0f)))
        val completed = provider.collectResults(frames = emptyFlow(), count = 2)
        assertEquals(
            "வணக்கம்",
            assertIs<TranscriptionResult.Success>(completed[1]).segment.text,
        )
    }

    @Test
    fun `given engine failure then result is failed`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        engine.enqueue(TranscriptionEngineOutput.Failed("native failure"))

        val results = provider.collectResults(count = 2)

        val result = assertIs<TranscriptionResult.Failed>(results[1])
        assertEquals(TranscriptionError.TranscriptionFailed, result.error)
        assertEquals("native failure", result.message)
    }

    @Test
    fun `given provider is not set up then transcribe emits idle`() = runTest {
        val provider = createProvider()

        val results = provider.collectResults(count = 1)

        assertEquals(listOf<TranscriptionResult>(TranscriptionResult.Idle), results)
    }

    @Test
    fun `given bundled vad setup failure then setup fails`() = runTest {
        voiceDetector.setupSucceeds = false

        val provider = createProvider()
        val result = provider.setUp(MODEL_ID)

        assertTrue(result.isFailure)
        assertFalse(voiceDetector.isSetup)
    }

    @Test
    fun `given unpresent model then setup fails without warming up engine`() = runTest {
        models[MODEL_ID] = sttModel(MODEL_ID, MODEL_URI, "zipformer")
            .copy(state = STTModelState.UN_AVAILABLE)

        val provider = createProvider()
        val result = provider.setUp(MODEL_ID)

        assertTrue(result.isFailure)
        assertEquals(0, engine.warmUpCount)
    }

    @Test
    fun `given clean up then resources are released`() = runTest {
        val provider = createProvider()
        setupProvider(provider)

        provider.close()

        assertEquals(1, engine.closeCount)
        assertEquals(1, voiceDetector.closeCount)
        assertEquals(
            listOf<TranscriptionResult>(TranscriptionResult.Idle),
            provider.collectResults(count = 1),
        )
    }

    private suspend fun setupProvider(
        provider: TranscriptionResultsProvider,
        modelId: String = MODEL_ID,
    ) = provider.setUp(modelId).getOrThrow()

    private suspend fun TranscriptionResultsProvider.collectResults(
        frames: Flow<ShortArray> = flowOf(ShortArray(8)),
        count: Int,
    ): List<TranscriptionResult> = transcribe(frames).take(count).toList()

    private fun TestScope.createProvider() = TranscriptionResultsProvider(
        repository = FakeSTTModelsRepository(models),
        engine = engine,
        voiceDetector = voiceDetector,
        punctuator = punctuator,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        directoryResolver = { uri -> directories[uri]?.toOkioPath() },
    )

    private fun sttModel(
        modelId: String,
        uri: String,
        engine: String,
    ): STTModel = STTModel(
        modelId = modelId,
        name = modelId,
        displayName = modelId,
        engine = engine,
        state = STTModelState.DOWNLOADED,
        localModelURI = uri,
    )

    companion object {
        private const val MODEL_ID = "zipformer-en-2023-06-26"
        private const val HINDI_MODEL_ID = "zipformer-hi-indic-lekhan"
        private const val PUNCTUATION_ADD_ON = "punctuation"

        private const val MODEL_URI = "dir://models/en"
        private const val PUNCTUATION_URI = "dir://models/punctuation"
    }
}
