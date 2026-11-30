@file:OptIn(ExperimentalCoroutinesApi::class)

package com.eva.speech_enhancements

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.eva.speech_enhancements.audio.TestResampler
import com.eva.speech_enhancements.audio.VirtualAudioProvider
import com.eva.speech_enhancements.metrics.EnhancementMetrics
import com.eva.speech_enhancements.provider.ModelPathProvider
import java.io.File
import kotlin.math.sqrt
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.junit.runners.Parameterized


@RunWith(Parameterized::class)
class ResampledRateEnhancerTests(private val sampleRate: Int) {

    lateinit var context: Context
    lateinit var modelPathProvider: ModelPathProvider
    lateinit var instance: ClearSpeechEnhancer

    @get:Rule
    val tempDirRule = TemporaryFolder()

    @BeforeTest
    fun setup() {
        context = InstrumentationRegistry.getInstrumentation().context
        modelPathProvider = ModelPathProvider(context)
    }

    @AfterTest
    fun cleanUp() {
        if (::instance.isInitialized) instance.close()
    }

    @Test
    fun enhanced_output_matches_the_48khz_reference() = runTest(timeout = TEST_TIMEOUT) {
        val noisy48 = readClip(TEST_AUDIO_DIR, SAMPLE_RATE)
        val clean48 = readClip(CLEAR_AUDIO_DIR, SAMPLE_RATE)

        advanceUntilIdle()
        assertThat(noisy48.size).isEqualTo(clean48.size)
        assertThat(noisy48.isNotEmpty()).isTrue()

        instance = ClearSpeechEnhancerImpl(modelDir())
        val reference48 = enhanceAt(SAMPLE_RATE, noisy48)
        val siSdr48 = EnhancementMetrics.siSdrDb(reference = clean48, estimate = reference48)

        val input = readClip(TEST_AUDIO_DIR, sampleRate)
        val clean = readClip(CLEAR_AUDIO_DIR, sampleRate)
        assertThat(input.size).isEqualTo(clean.size)

        val enhanced = enhanceAt(sampleRate, input)

        advanceUntilIdle()
        assertThat(enhanced.size).isEqualTo(input.size)
        assertThat(enhanced.all { it.isFinite() }).isTrue()
        assertThat(instance.latencySamples).isEqualTo(expectedLatency(sampleRate))

        // Same content, same enhancement: bring the 48 kHz result into this rate.
        val referenceAtRate = TestResampler.resample(reference48, SAMPLE_RATE, sampleRate)
        val correlation = correlationWithMargin(referenceAtRate, enhanced, sampleRate / 10)

        // And the enhancement must stay as useful against the clean ground truth as it is
        // at the model rate.
        val siSdr = EnhancementMetrics.siSdrDb(reference = clean, estimate = enhanced)

        advanceUntilIdle()
        assertThat(correlation > MIN_CORRELATION).isTrue()
        assertThat(siSdr > siSdr48 - MAX_SDR_DROP_DB).isTrue()
    }

    private suspend fun TestScope.enhanceAt(rate: Int, samples: FloatArray): FloatArray {
        // reset() makes the previous finished stream replayable; prepare() switches the
        // resampling mirror when the rate changes.
        instance.reset()
        instance.prepare(rate)
        advanceUntilIdle()
        return instance.enhanceOffline(samples, chunkSize = rate / 2)
    }

    /** Reads a clip; the model rate lives in `test_audio`/`clear_audio`, other rates in `_<rate>`. */
    private fun readClip(baseDir: String, rate: Int): FloatArray {
        val dir = if (rate == SAMPLE_RATE) baseDir else "${baseDir}_$rate"
        return VirtualAudioProvider.readWav(copyAssetClip(dir, CLIP_NAME))
    }

    private suspend fun modelDir(): File = tempDirRule.newFolder()
        .also { modelPathProvider.copyAssetsToModelDir(it) }

    private fun copyAssetClip(assetDir: String, assetName: String): File {
        val destination = File(tempDirRule.newFolder(), assetName)
        context.assets.open("$assetDir/$assetName").use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        return destination
    }

    private fun expectedLatency(rate: Int): Int =
        if (rate == SAMPLE_RATE) 1440 else kotlin.math.round(1440.0 * rate / SAMPLE_RATE).toInt()

    private fun rms(samples: FloatArray): Double {
        var sum = 0.0
        for (value in samples) sum += value.toDouble() * value
        return if (samples.isEmpty()) 0.0 else sqrt(sum / samples.size)
    }

    /** Zero-lag normalized cross-correlation, skipping [margin] samples on both ends. */
    private fun correlationWithMargin(a: FloatArray, b: FloatArray, margin: Int): Double {
        val n = minOf(a.size, b.size)
        if (n <= 2 * margin) return 0.0
        var dot = 0.0
        var energyA = 0.0
        var energyB = 0.0
        for (i in margin until n - margin) {
            val x = a[i].toDouble()
            val y = b[i].toDouble()
            dot += x * y
            energyA += x * x
            energyB += y * y
        }
        return dot / (sqrt(energyA * energyB) + 1e-12)
    }

    private companion object {

        private val TEST_TIMEOUT = 5.minutes
        private const val TAG = "ResampledRateEnhancerTest"

        const val TEST_AUDIO_DIR = "test_audio"
        const val CLEAR_AUDIO_DIR = "clear_audio"
        const val CLIP_NAME = "p234_017.wav"
        const val SAMPLE_RATE = 48_000

        // Measured ~0.999 on the host end-to-end check; allows for the ffmpeg/test resampler.
        const val MIN_CORRELATION = 0.90

        // The enhancer may lose this much SI-SDR relative to the 48 kHz pass at any rate.
        const val MAX_SDR_DROP_DB = 4.0

        // Every standard audio rate the manager accepts (8 kHz - 96 kHz)
        @JvmStatic
        @Parameterized.Parameters(name = "{0} Hz")
        fun sampleRates(): List<Int> = listOf(
            8_000, 11_025, 12_000, 16_000, 22_050, 24_000, 32_000, 44_100, 88_200, 96_000,
        )
    }
}
