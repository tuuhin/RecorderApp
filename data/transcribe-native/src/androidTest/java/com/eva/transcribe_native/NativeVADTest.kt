package com.eva.transcribe_native

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.hasMessage
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import com.eva.transcribe_native.testing.AssetsToFileConvertor
import com.eva.transcribe_native.testing.sampleReader
import com.eva.transcribe_native.testing.wavFileToShortArray
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeVADTest {

    private lateinit var vad: NativeVAD
    private lateinit var fileProvider: AssetsToFileConvertor

    @get:Rule
    val tempDirectory = TemporaryFolder()

    @BeforeTest
    fun setup() {
        vad = NativeVAD()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fileProvider = AssetsToFileConvertor(context.assets)
    }

    @AfterTest
    fun tearDown() {
        if (::vad.isInitialized) vad.close()
        tempDirectory.delete()
    }

    @Test
    fun test_vad_is_not_initialized_by_default() {
        assertThat(vad.isInitialized).isFalse()
    }

    @Test
    fun test_vad_init_with_model_path() = runTest {
        val isInitialized = vad.initialize(vadModelPath())

        assertThat(isInitialized).isTrue()
        assertThat(vad.isInitialized).isTrue()
    }

    @Test
    fun test_vad_initialize_twice_returns_false() = runTest {
        val modelPath = vadModelPath()
        assertThat(vad.initialize(modelPath)).isTrue()

        assertThat(vad.initialize(modelPath)).isFalse()
    }

    @Test
    fun test_vad_initialize_unsupported_sample_rate_throws_exception() {
        assertFailure {
            vad.initialize("/tmp/vad_model.onnx", sampleRate = 48_000)
        }.isInstanceOf(IllegalArgumentException::class)
            .hasMessage("VAD requires 8kHz or 16kHz sample rate.")
    }

    @Test
    fun test_processFrame_when_uninitialized_throws_exception() {
        val silenceShorts = ShortArray(640) { 0 }

        assertFailure {
            vad.processFrame(silenceShorts)
        }.isInstanceOf(IllegalStateException::class)
            .hasMessage("Transcription handle was released, create a new instance to continue")
    }

    @Test
    fun test_processFrame_with_empty_array_returns_no_speech() = runTest {
        vad.initialize(vadModelPath())

        val result = vad.processFrame(ShortArray(0))

        assertThat(result.isSpeech).isEqualTo(false)
    }

    @Test
    fun test_processFrame_with_silence_returns_no_speech() = runTest {
        vad.initialize(vadModelPath())

        val result = vad.processFrame(ShortArray(640) { 0 })

        assertThat(result.isSpeech).isFalse()
    }

    @Test
    fun test_process_frame_streaming_entire_wav_file() = runTest {
        vad.initialize(vadModelPath())

        val tempFolder = tempDirectory.newFolder()
        val audioFile = fileProvider.convertToFile("test_wavs/0.wav", tempFolder)

        val pcmShorts = audioFile.wavFileToShortArray()
        var containsSpeech = false
        sampleReader(
            initialState = false,
            chunkSize = 640,
            fullContentArray = pcmShorts,
            totalSize = pcmShorts.size,
        ) {
            val result = vad.processFrame(it)
            if (result.isSpeech) containsSpeech = true
        }

        assertThat(containsSpeech).isTrue()
    }

    @Test
    fun test_flush_emits_speech_segments() = runTest {
        vad.initialize(vadModelPath())

        val tempFolder = tempDirectory.newFolder()
        val audioFile = fileProvider.convertToFile("test_wavs/0.wav", tempFolder)

        val pcmShorts = audioFile.wavFileToShortArray()
        sampleReader(
            initialState = 0,
            chunkSize = 640,
            fullContentArray = pcmShorts,
            totalSize = pcmShorts.size,
        ) { vad.processFrame(it) }

        vad.flushSpeechSegments()

        // Segments are buffered in the channel, so the first one is available
        // without collecting concurrently.
        val segment = withTimeout(5.seconds) { vad.segments.first() }
        assertThat(segment.samples.isNotEmpty()).isTrue()
    }

    @Test
    fun test_resetState_clears_pending_buffers_without_error() = runTest {
        vad.initialize(vadModelPath())

        vad.processFrame(ShortArray(300) { 100 })

        vad.resetState()

        val freshFrameResult = vad.processFrame(ShortArray(640) { 0 })
        assertThat(freshFrameResult.isSpeech).isEqualTo(false)
    }

    @Test
    fun test_multiple_instances_can_exist_independently() = runTest {
        val modelPath = vadModelPath()

        NativeVAD().use { vad1 ->
            NativeVAD().use { vad2 ->
                assertThat(vad1.initialize(modelPath)).isTrue()
                assertThat(vad2.initialize(modelPath)).isTrue()

                assertThat(vad1.isInitialized).isTrue()
                assertThat(vad2.isInitialized).isTrue()

                vad1.close()

                assertThat(vad1.isInitialized).isFalse()
                assertThat(vad2.isInitialized).isTrue()
            }
        }
    }

    private suspend fun vadModelPath(): String {
        return fileProvider.convertToFile("vad/silero_vad.onnx", tempDirectory.newFolder()).absolutePath
    }
}
