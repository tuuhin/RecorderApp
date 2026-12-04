package com.eva.transcribe_core.data.transcription

import android.content.res.AssetManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eva.transcribe_core.domain.models.TranscriptionEngineOutput
import com.eva.transcribe_native.vad.AndroidVadSegment
import java.io.BufferedInputStream
import java.io.File
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toOkioPath
import org.junit.AfterClass
import org.junit.Assume
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device level smoke test for the native streaming pipeline used by
 * [com.eva.transcribe_core.data.TranscriptionResultsProvider]: a real ZipFormer model plus the Silero VAD.
 */
@RunWith(AndroidJUnit4::class)
class NativeTranscriptionPipelineTest {

    @Test
    fun zip_former_engine_produces_realtime_text_from_wav() = runBlocking {
        val engine = ZipFormerTranscriptionEngineImpl()
        try {
            engine.warmUp(modelDirectory.toOkioPath()).getOrThrow()

            var realtimeText = ""
            var offset = 0
            while (offset < speechSamples.size) {
                val end = minOf(offset + CHUNK_SAMPLES, speechSamples.size)
                val output = engine.processSegment(speechSamples.copyOfRange(offset, end))
                if (output is TranscriptionEngineOutput.Segment && output.text.isNotBlank()) {
                    realtimeText = output.text
                }
                offset += CHUNK_SAMPLES
            }

            assertTrue(realtimeText.isNotBlank(), "expected non blank realtime transcription")
        } finally {
            engine.close()
        }
    }

    @Test
    fun voice_detector_completes_at_least_one_speech_segment() = runBlocking {
        val detector = VoiceDetectorImpl()
        var collector: Job? = null
        try {
            assertTrue(detector.setup(vadFile.toOkioPath()), "failed to setup the voice detector")

            val completed = mutableListOf<AndroidVadSegment>()
            collector = launch { detector.vadSegments.collect { completed += it } }

            var offset = 0
            while (offset < vadSamples.size) {
                val end = minOf(offset + CHUNK_SAMPLES, vadSamples.size)
                detector.processFrame(vadSamples.copyOfRange(offset, end))
                offset += CHUNK_SAMPLES
            }

            detector.flush()

            withTimeout(5.seconds) {
                while (completed.isEmpty()) delay(20)
            }

            assertTrue(completed.isNotEmpty(), "expected at least one completed vad segment")
        } finally {
            collector?.cancelAndJoin()
            detector.close()
        }
    }

    companion object {
        private const val CHUNK_SAMPLES = 1600

        private lateinit var testRoot: File
        private lateinit var modelDirectory: File
        private lateinit var vadFile: File
        private lateinit var speechSamples: ShortArray
        private lateinit var vadSamples: ShortArray

        @BeforeClass
        @JvmStatic
        fun prepareFixtures() {
            // native libs only ship for arm ABIs, skip on x86 emulators instead of failing
            Assume.assumeTrue(
                "native transcription libraries are unavailable on this device",
                runCatching {
                    System.loadLibrary("native_zipformer")
                    System.loadLibrary("native_vad")
                }.isSuccess,
            )

            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val assets = context.assets

            testRoot = File(context.cacheDir, "native-transcription-pipeline-${System.nanoTime()}")
            modelDirectory = File(testRoot, "zip_former").apply { mkdirs() }

            assets.copyAsset("zip_former/encoder.onnx", File(modelDirectory, "encoder.onnx"))
            assets.copyAsset("zip_former/decoder.onnx", File(modelDirectory, "decoder.onnx"))
            assets.copyAsset("zip_former/joiner.onnx", File(modelDirectory, "joiner.onnx"))
            assets.copyAsset("zip_former/tokens.txt", File(modelDirectory, "tokens.txt"))

            File(testRoot, "vad").mkdirs()
            vadFile = File(testRoot, "vad/silero_vad.onnx")
            assets.copyAsset("vad/silero_vad.onnx", vadFile)

            val speechFile = File(testRoot, "speech.wav")
            assets.copyAsset("test_wavs/1.wav", speechFile)
            speechSamples = speechFile.readPcmSamples()

            val vadWavFile = File(testRoot, "vad.wav")
            assets.copyAsset("test_wavs/0.wav", vadWavFile)
            vadSamples = vadWavFile.readPcmSamples()
        }

        @AfterClass
        @JvmStatic
        fun clearFixtures() {
            if (::testRoot.isInitialized) testRoot.deleteRecursively()
        }

        private fun AssetManager.copyAsset(assetPath: String, destination: File) {
            open(assetPath).use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        }

        private fun File.readPcmSamples(): ShortArray {
            val sampleCount = ((length() - WAV_HEADER_BYTES).coerceAtLeast(0L) / 2).toInt()
            val samples = ShortArray(sampleCount)

            BufferedInputStream(inputStream()).use { stream ->
                stream.skip(WAV_HEADER_BYTES)
                val bytes = ByteArray(8192)
                var index = 0
                while (index < sampleCount) {
                    val toRead = minOf(bytes.size, (sampleCount - index) * 2)
                    val read = stream.read(bytes, 0, toRead)
                    if (read <= 0) break
                    var byteIndex = 0
                    while (byteIndex + 1 < read && index < sampleCount) {
                        val low = bytes[byteIndex].toInt() and 0xFF
                        val high = bytes[byteIndex + 1].toInt()
                        samples[index++] = ((high shl 8) or low).toShort()
                        byteIndex += 2
                    }
                }
            }
            return samples
        }

        private const val WAV_HEADER_BYTES = 44L
    }
}
