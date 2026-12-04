package com.eva.transcribe_native

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.hasMessage
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.eva.transcribe_native.models.TranscriptionSegments
import com.eva.transcribe_native.testing.AssetsToFileConvertor
import com.eva.transcribe_native.testing.wavFileToShortArray
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeZipFormerTest {

    private lateinit var zipFormer: NativeZipFormer
    private lateinit var fileProvider: AssetsToFileConvertor

    @get:Rule
    val tempDirectory = TemporaryFolder()

    @BeforeTest
    fun setup() {
        zipFormer = NativeZipFormer()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fileProvider = AssetsToFileConvertor(context.assets)
    }

    @AfterTest
    fun tearDown() {
        if (::zipFormer.isInitialized) zipFormer.close()
        tempDirectory.delete()
    }

    @Test
    fun test_if_zip_former_is_not_initialized_by_default() {
        assertThat(zipFormer.isInitialized).isFalse()
    }

    @Test
    fun test_zip_former_init_and_close_step() = runTest {
        val modelFiles = prepareZipFormerFiles()

        val isInitialized = zipFormer.initialize(
            encoderPath = modelFiles.encoderPath,
            decoderPath = modelFiles.decoderPath,
            joinerPath = modelFiles.joinerPath,
            tokensPath = modelFiles.tokensPath,
        )

        assertThat(isInitialized).isTrue()
        assertThat(zipFormer.isInitialized).isTrue()
    }

    @Test
    fun test_zip_former_init_missing_file_throws_exception() {
        val invalidPath = "/non/existent/path/file.onnx"

        assertFailure {
            zipFormer.initialize(
                encoderPath = invalidPath,
                decoderPath = invalidPath,
                joinerPath = invalidPath,
                tokensPath = invalidPath,
            )
        }.isInstanceOf(IllegalArgumentException::class)
    }

    @Test
    fun test_zip_former_reinitialization_returns_false() = runTest {
        val modelFiles = prepareZipFormerFiles()

        val firstInit = zipFormer.initialize(
            modelFiles.encoderPath,
            modelFiles.decoderPath,
            modelFiles.joinerPath,
            modelFiles.tokensPath,
        )
        assertThat(firstInit).isTrue()

        val secondInit = zipFormer.initialize(
            modelFiles.encoderPath,
            modelFiles.decoderPath,
            modelFiles.joinerPath,
            modelFiles.tokensPath,
        )
        assertThat(secondInit).isFalse()
    }

    @Test
    fun test_processFrame_when_uninitialized_throws_exception() {
        val sampleAudio = ShortArray(1600) { 0 }

        assertFailure {
            zipFormer.processFrame(sampleAudio)
        }.isInstanceOf(IllegalStateException::class)
            .hasMessage("Transcription handle was released, create a new instance to continue")
    }

    @Test
    fun test_processFrame_with_empty_array_returns_null() = runTest {
        val modelFiles = prepareZipFormerFiles()
        zipFormer.initialize(
            modelFiles.encoderPath,
            modelFiles.decoderPath,
            modelFiles.joinerPath,
            modelFiles.tokensPath,
        )

        val result = zipFormer.processFrame(shortArrayOf())
        assertThat(result).isNull()
    }

    @Test
    fun test_processFrame_with_silence_returns_null() = runTest {
        val modelFiles = prepareZipFormerFiles()
        zipFormer.initialize(
            modelFiles.encoderPath,
            modelFiles.decoderPath,
            modelFiles.joinerPath,
            modelFiles.tokensPath,
        )

        val audioFrame = ShortArray(16_000) { 0 }
        assertThat(zipFormer.processFrame(audioFrame)).isNull()
    }

    @Test
    fun test_reset_on_initialized_instance_executes_safely() = runTest {
        val modelFiles = prepareZipFormerFiles()
        zipFormer.initialize(
            modelFiles.encoderPath,
            modelFiles.decoderPath,
            modelFiles.joinerPath,
            modelFiles.tokensPath,
        )

        assertThat(zipFormer.reset()).isNull()
        assertThat(zipFormer.isInitialized).isTrue()
    }

    @Test
    fun test_multiple_instances_can_exist_independently() = runTest {
        val modelFiles = prepareZipFormerFiles()

        NativeZipFormer().use { zipFormer1 ->
            NativeZipFormer().use { zipFormer2 ->
                val init1 = zipFormer1.initialize(
                    modelFiles.encoderPath,
                    modelFiles.decoderPath,
                    modelFiles.joinerPath,
                    modelFiles.tokensPath,
                )
                val init2 = zipFormer2.initialize(
                    modelFiles.encoderPath,
                    modelFiles.decoderPath,
                    modelFiles.joinerPath,
                    modelFiles.tokensPath,
                )

                assertThat(init1).isTrue()
                assertThat(init2).isTrue()

                zipFormer1.close()

                assertThat(zipFormer1.isInitialized).isFalse()
                assertThat(zipFormer2.isInitialized).isTrue()
            }
        }
    }

    @Test
    fun test_process_frame_with_wav_file_returns_transcript() = runTest {
        val modelFiles = prepareZipFormerFiles()
        zipFormer.initialize(
            modelFiles.encoderPath,
            modelFiles.decoderPath,
            modelFiles.joinerPath,
            modelFiles.tokensPath,
        )

        val tempFolder = tempDirectory.newFolder()
        val audioFile = fileProvider.convertToFile("test_wavs/1.wav", tempFolder)

        val pcmShorts = audioFile.wavFileToShortArray()

        val chunkSize = 16_000
        var offset = 0
        var lastTranscript: TranscriptionSegments? = null

        while (offset < pcmShorts.size) {
            val end = minOf(offset + chunkSize, pcmShorts.size)
            val frame = pcmShorts.copyOfRange(offset, end)
            zipFormer.processFrame(frame)?.let { lastTranscript = it }
            offset += chunkSize
        }

        val tail = zipFormer.reset()
        assertThat(lastTranscript ?: tail).isNotNull()
    }

    private data class ZipFormerModelFiles(
        val encoderPath: String,
        val decoderPath: String,
        val joinerPath: String,
        val tokensPath: String,
    )

    private suspend fun prepareZipFormerFiles(): ZipFormerModelFiles = coroutineScope {
        val outDir = tempDirectory.newFolder()

        val op1 = async(Dispatchers.IO) {
            fileProvider.convertToFile("zip_former/encoder.onnx", outDir).absolutePath
        }
        val op2 = async(Dispatchers.IO) {
            fileProvider.convertToFile("zip_former/decoder.onnx", outDir).absolutePath
        }
        val op3 = async(Dispatchers.IO) {
            fileProvider.convertToFile("zip_former/joiner.onnx", outDir).absolutePath
        }
        val op4 = async(Dispatchers.IO) {
            fileProvider.convertToFile("zip_former/tokens.txt", outDir).absolutePath
        }

        ZipFormerModelFiles(
            encoderPath = op1.await(),
            decoderPath = op2.await(),
            joinerPath = op3.await(),
            tokensPath = op4.await(),
        )
    }
}
