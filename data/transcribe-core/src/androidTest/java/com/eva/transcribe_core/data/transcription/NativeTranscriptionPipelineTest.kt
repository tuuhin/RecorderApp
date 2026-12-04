package com.eva.transcribe_core.data.transcription

import android.content.Context
import android.content.res.AssetManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import com.eva.transcribe_native.vad.AndroidVadSegment
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toOkioPath
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeTranscriptionPipelineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var modelDirectory: File
    private lateinit var speechSamples: ShortArray
    private lateinit var vadSamples: ShortArray

    @BeforeTest
    fun setUp() {
        Assume.assumeTrue(
            "native transcription libraries are unavailable on this device",
            runCatching {
                System.loadLibrary("native_zipformer")
                System.loadLibrary("native_vad")
            }.isSuccess,
        )

        context = InstrumentationRegistry.getInstrumentation().targetContext
        val assets = context.assets

        modelDirectory = tempFolder.newFolder("zip_former")
        MODEL_FILES.forEach { fileName ->
            assets.copyAsset("zip_former/$fileName", File(modelDirectory, fileName))
        }

        speechSamples = assets.copyAssetToTemp("test_wavs/1.wav", "speech.wav").readPcmSamples()
        vadSamples = assets.copyAssetToTemp("test_wavs/0.wav", "vad.wav").readPcmSamples()
    }

    @AfterTest
    fun tearDown() {
        modelDirectory = File(tempFolder.root, "zip_former")
    }

    @Test
    fun zip_former_engine_produces_realtime_text_from_wav() = runBlocking {
        ZipFormerTranscriptionEngineImpl().use { engine ->
            engine.warmUp(modelDirectory.toOkioPath()).getOrThrow()

            var realtimeText = ""
            speechSamples.forEachChunk(CHUNK_SAMPLES) { chunk ->
                val output = engine.processSegment(chunk)
                if (output is TranscriptionEngineOutput.Segment && output.text.isNotBlank()) {
                    realtimeText = output.text
                }
            }

            assertTrue(realtimeText.isNotBlank(), "expected non blank realtime transcription")
        }
    }

    @Test
    fun voice_detector_completes_at_least_one_speech_segment() = runBlocking {
        val detector = VoiceDetectorImpl(context = context)
        detector.use { detector ->
            assertTrue(detector.setup(), "failed to setup the voice detector")

            val completed = mutableListOf<AndroidVadSegment>()
            val collector = launch { detector.vadSegments.collect { completed += it } }

            try {
                vadSamples.forEachChunk(CHUNK_SAMPLES) { chunk ->
                    detector.processFrame(chunk)
                }
                detector.flush()

                withTimeout(5.seconds) {
                    while (completed.isEmpty()) delay(20.milliseconds)
                }
            } finally {
                collector.cancelAndJoin()
            }

            assertTrue(completed.isNotEmpty(), "expected at least one completed vad segment")
        }
    }

    private fun AssetManager.copyAsset(assetPath: String, destination: File): File {
        open(assetPath).use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        return destination
    }

    private fun AssetManager.copyAssetToTemp(assetPath: String, fileName: String): File =
        copyAsset(assetPath, tempFolder.newFile(fileName))

    private fun ShortArray.forEachChunk(chunkSize: Int, block: suspend (ShortArray) -> Unit) =
        runBlocking {
            var offset = 0
            while (offset < size) {
                val end = minOf(offset + chunkSize, size)
                block(copyOfRange(offset, end))
                offset += chunkSize
            }
        }

    private fun File.readPcmSamples(): ShortArray {
        val pcmBytes = inputStream().use { stream ->
            stream.skip(WAV_HEADER_BYTES)
            stream.readBytes()
        }
        val buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return ShortArray(buffer.remaining()).also(buffer::get)
    }

    companion object {
        private const val CHUNK_SAMPLES = 1600
        private const val WAV_HEADER_BYTES = 44L
        private val MODEL_FILES = listOf("encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt")
    }
}
