@file:OptIn(ExperimentalCoroutinesApi::class)

package com.eva.speech_enhancements

import android.content.Context
import android.os.Debug
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.eva.speech_enhancements.audio.VirtualAudioProvider
import com.eva.speech_enhancements.benchmark.BENCHMARK_FILE_NAME
import com.eva.speech_enhancements.benchmark.BENCHMARK_STATUS_OK
import com.eva.speech_enhancements.benchmark.BenchmarkMeta
import com.eva.speech_enhancements.benchmark.BenchmarkPass
import com.eva.speech_enhancements.benchmark.BenchmarkReport
import com.eva.speech_enhancements.benchmark.BenchmarkRow
import com.eva.speech_enhancements.provider.ModelPathProvider
import java.io.File
import java.util.concurrent.Executors
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.fail
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/**
 * Device benchmark for DeepFilterNet 3: feeds one 48 kHz clip through the streaming API at
 * several chunk sizes and reports wall time, work-thread CPU time and the realtime factor.
 *
 * Results are logged under the `DFN_BENCH` tag and written to `dfn_benchmark.json` in the
 * instrumentation's external files dir, where CI picks them up as an artifact.
 *
 * The numbers are informational; only structural expectations (output length, positive
 * timings) are asserted, so a slow device cannot fail the build.
 */
@RunWith(AndroidJUnit4::class)
class SpeechEnhancerBenchmarkTests {

    private lateinit var context: Context
    private lateinit var modelPathProvider: ModelPathProvider

    @get:Rule
    val tempDirRule = TemporaryFolder()

    @BeforeTest
    fun requireTestAssets() {
        context = InstrumentationRegistry.getInstrumentation().context
        modelPathProvider = ModelPathProvider(context)
        assumeTrue(
            "model assets are missing; run data/speech-enhancements/build_tests_assets.sh",
            MODEL_ASSETS.all { assetExists(it) },
        )
        assumeTrue(
            "$CLIP_ASSET is missing; run data/speech-enhancements/build_tests_assets.sh",
            assetExists(CLIP_ASSET),
        )
    }

    @Test
    fun chunk_sweep_reports_wall_cpu_and_realtime_factor(): Unit = runTest(timeout = 15.minutes) {
        val input = VirtualAudioProvider.readWav(copyClip())
        assertThat(input.isNotEmpty()).isTrue()

        val modelDir = tempDirRule.newFolder().also { modelPathProvider.copyAssetsToModelDir(it) }
        val modelFiles = modelDir.listFiles().orEmpty().filter { it.isFile }.sortedBy { it.name }
        val latencySamples = ClearSpeechEnhancerImpl(modelDir).use { it.latencySamples }

        val dispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        val rows = dispatcher.use { dispatcher ->
            CHUNK_CONFIGS.map { config -> benchmark(modelDir, input, config, dispatcher) }
        }

        val report = BenchmarkReport(
            meta = BenchmarkMeta(
                clipName = CLIP_NAME,
                sampleRate = SAMPLE_RATE,
                clipSamples = input.size,
                latencySamples = latencySamples,
                modelFileSizes = modelFiles.associate { it.name to it.length() },
                warmPasses = WARM_PASSES,
                chunkFrames = listOf(1) + FORWARD_LOOKING_FRAMES,
            ),
            rows = rows,
        )
        report.log()

        val reportFile = File(context.getExternalFilesDir(null), BENCHMARK_FILE_NAME)
        report.writeTo(reportFile)
        assertThat(reportFile.exists()).isTrue()

        rows.firstOrNull { !it.forwardLooking && it.status != BENCHMARK_STATUS_OK }?.let { failed ->
            fail("${failed.label} failed: ${failed.status}")
        }

        rows.filter { it.status == BENCHMARK_STATUS_OK }.forEach { row ->
            val cold = row.cold
            assertThat(row.outputSamples).isEqualTo(input.size)
            assertThat(cold != null && cold.wallNanos > 0L).isTrue()
            assertThat(row.warm.size).isEqualTo(WARM_PASSES)
            assertThat(row.warm.all { it.wallNanos > 0L }).isTrue()
            assertThat(report.realtimeFactor(row.meanWarmWallNanos) > 0.0).isTrue()
        }
    }

    private suspend fun benchmark(
        modelDir: File,
        input: FloatArray,
        config: ChunkConfig,
        dispatcher: CoroutineDispatcher,
    ): BenchmarkRow {
        val chunkSize = if (config.chunkSamples == WHOLE_FILE) input.size else config.chunkSamples
        val enhancer = ClearSpeechEnhancerImpl(modelDir, dispatcher)
        return try {
            enhancer.prepare(SAMPLE_RATE)
            val cold = enhancer.timedPass(input, chunkSize, dispatcher)
            val warm = buildList {
                repeat(WARM_PASSES) {
                    enhancer.reset()
                    add(enhancer.timedPass(input, chunkSize, dispatcher))
                }
            }
            BenchmarkRow(
                label = config.label,
                chunkSamples = chunkSize,
                chunkFrames = config.chunkFrames,
                forwardLooking = config.forwardLooking,
                cold = cold.timing,
                warm = warm.map { it.timing },
                outputSamples = cold.outputSamples,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            BenchmarkRow(
                label = config.label,
                chunkSamples = chunkSize,
                chunkFrames = config.chunkFrames,
                forwardLooking = config.forwardLooking,
                cold = null,
                warm = emptyList(),
                outputSamples = 0,
                status = "error: ${e.javaClass.simpleName}: ${e.message}",
            )
        } finally {
            enhancer.close()
        }
    }

    /** Times one pass on [dispatcher] so wall and thread CPU time belong to the same thread. */
    private suspend fun ClearSpeechEnhancer.timedPass(
        input: FloatArray,
        chunkSize: Int,
        dispatcher: CoroutineDispatcher,
    ): TimedPass = withContext(dispatcher) {
        val wallStart = System.nanoTime()
        val cpuStart = Debug.threadCpuTimeNanos()
        val output = enhanceOffline(input, chunkSize = chunkSize)
        val cpuEnd = Debug.threadCpuTimeNanos()
        val wallEnd = System.nanoTime()
        TimedPass(
            outputSamples = output.size,
            timing = BenchmarkPass(
                wallNanos = wallEnd - wallStart,
                cpuNanos = if (cpuStart < 0L || cpuEnd < 0L) CPU_TIME_UNAVAILABLE else cpuEnd - cpuStart,
            ),
        )
    }

    private fun copyClip(): File {
        val destination = File(tempDirRule.newFolder(), CLIP_NAME)
        context.assets.open(CLIP_ASSET).use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        return destination
    }

    private fun assetExists(assetPath: String): Boolean =
        runCatching { context.assets.open(assetPath).close() }.isSuccess

    private data class ChunkConfig(
        val label: String,
        val chunkSamples: Int,
        val chunkFrames: Int,
        val forwardLooking: Boolean,
    )

    private data class TimedPass(
        val outputSamples: Int,
        val timing: BenchmarkPass,
    )

    private companion object {
        const val SAMPLE_RATE = 48_000
        const val HOP_SIZE = 480
        const val WARM_PASSES = 3
        const val WHOLE_FILE = 0
        const val CPU_TIME_UNAVAILABLE = -1L
        const val CLIP_NAME = "p234_017.wav"
        const val TEST_AUDIO_DIR = "test_audio"
        const val MODEL_ASSET_DIR = "model"
        const val CLIP_ASSET = "$TEST_AUDIO_DIR/$CLIP_NAME"

        val MODEL_ASSETS = listOf("config.ini", "enc.onnx", "erb_dec.onnx", "df_dec.onnx")
            .map { "$MODEL_ASSET_DIR/$it" }

        // frame counts beyond a single hop are forward-looking: the engine may process them as
        // one multi-hop call, so a failure is reported instead of failing the build
        val FORWARD_LOOKING_FRAMES = listOf(2, 4, 5, 10)

        val CHUNK_CONFIGS = listOf(
            ChunkConfig(
                label = "whole file",
                chunkSamples = WHOLE_FILE,
                chunkFrames = 0,
                forwardLooking = false,
            ),
            ChunkConfig(
                label = "480 samples (1 frame)",
                chunkSamples = HOP_SIZE,
                chunkFrames = 1,
                forwardLooking = false,
            ),
        ) + FORWARD_LOOKING_FRAMES.map { frames ->
            ChunkConfig(
                label = "${frames * HOP_SIZE} samples ($frames frames)",
                chunkSamples = frames * HOP_SIZE,
                chunkFrames = frames,
                forwardLooking = true,
            )
        }
    }
}
