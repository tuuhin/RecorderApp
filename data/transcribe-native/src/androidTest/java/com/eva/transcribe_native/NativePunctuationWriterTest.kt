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
import com.eva.transcribe_native.testing.AssetsToFileConvertor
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
class NativePunctuationWriterTest {

    private lateinit var punctuationWriter: NativePunctuationWriter
    private lateinit var fileProvider: AssetsToFileConvertor

    @get:Rule
    val tempDirectory = TemporaryFolder()

    @BeforeTest
    fun setup() {
        punctuationWriter = NativePunctuationWriter()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fileProvider = AssetsToFileConvertor(context.assets)
    }

    @AfterTest
    fun tearDown() {
        if (::punctuationWriter.isInitialized) punctuationWriter.close()
        tempDirectory.delete()
    }

    @Test
    fun test_isInitialized_returns_false_initially() {
        assertThat(punctuationWriter.isInitialized).isFalse()
    }

    @Test
    fun test_processText_when_uninitialized_throws_illegal_state_exception() {
        assertFailure {
            punctuationWriter.processText("hello world")
        }.isInstanceOf(IllegalStateException::class)
            .hasMessage("Transcription handle was released, create a new instance to continue")
    }

    @Test
    fun test_initialize_with_invalid_model_path_returns_false() {
        val result = punctuationWriter.initialize(
            "/invalid/path/to/non_existent_model.onnx",
            vocabPath = "/invalid/path/to/vocab.vocab",
        )

        assertThat(result).isFalse()
        assertThat(punctuationWriter.isInitialized).isFalse()
    }

    @Test
    fun test_initialize_with_valid_model_returns_true_and_sets_isInitialized() = runTest {
        val modelFiles = preparePunctuationModelFiles()

        val result = punctuationWriter.initWithFiles(modelFiles)

        assertThat(result).isTrue()
        assertThat(punctuationWriter.isInitialized).isTrue()
    }

    @Test
    fun test_processText_with_empty_string_returns_null() = runTest {
        val modelFiles = preparePunctuationModelFiles()
        punctuationWriter.initWithFiles(modelFiles)

        assertThat(punctuationWriter.processText("")).isNull()
    }

    @Test
    fun test_processText_with_valid_input_returns_punctuated_text() = runTest {
        val modelFiles = preparePunctuationModelFiles()
        punctuationWriter.initWithFiles(modelFiles)

        val result = punctuationWriter.processText("how are you doing today")

        assertThat(result).isNotNull()
        assertThat(result?.isNotEmpty() == true).isTrue()
    }

    @Test
    fun test_processText_multiple_calls_succeed() = runTest {
        val modelFiles = preparePunctuationModelFiles()
        punctuationWriter.initWithFiles(modelFiles)

        val firstResult = punctuationWriter.processText("hello world")
        val secondResult = punctuationWriter.processText("what time is it")

        assertThat(firstResult).isNotNull()
        assertThat(secondResult).isNotNull()
    }

    @Test
    fun test_close_resets_isInitialized_and_subsequent_processText_fails() = runTest {
        val modelFiles = preparePunctuationModelFiles()
        punctuationWriter.initWithFiles(modelFiles)
        assertThat(punctuationWriter.isInitialized).isTrue()

        punctuationWriter.close()

        assertThat(punctuationWriter.isInitialized).isFalse()
        assertFailure {
            punctuationWriter.processText("hello world")
        }.isInstanceOf(IllegalStateException::class)
            .hasMessage("Transcription handle was released, create a new instance to continue")
    }

    @Test
    fun test_close_is_idempotent() = runTest {
        punctuationWriter.close()
        punctuationWriter.close()

        val modelFiles = preparePunctuationModelFiles()
        punctuationWriter.initWithFiles(modelFiles)

        punctuationWriter.close()
        punctuationWriter.close()

        assertThat(punctuationWriter.isInitialized).isFalse()
    }

    @Test
    fun test_can_reinitialize_after_close() = runTest {
        val modelFiles = preparePunctuationModelFiles()
        punctuationWriter.initWithFiles(modelFiles)
        punctuationWriter.close()
        assertThat(punctuationWriter.isInitialized).isFalse()

        val reinitResult = punctuationWriter.initWithFiles(modelFiles)
        assertThat(reinitResult).isTrue()
        assertThat(punctuationWriter.isInitialized).isTrue()

        assertThat(punctuationWriter.processText("testing reinitialization")).isNotNull()
    }

    @Test
    fun test_use_block_automatically_closes_instance() = runTest {
        val modelFiles = preparePunctuationModelFiles()
        lateinit var writerRef: NativePunctuationWriter

        NativePunctuationWriter().use { writer ->
            writerRef = writer
            writer.initWithFiles(modelFiles)
            assertThat(writer.isInitialized).isTrue()
            assertThat(writer.processText("inside use block")).isNotNull()
        }

        assertThat(writerRef.isInitialized).isFalse()
    }

    @Test
    fun test_multiple_instances_can_exist_and_operate_independently() = runTest {
        val modelFiles = preparePunctuationModelFiles()

        NativePunctuationWriter().use { writer1 ->
            NativePunctuationWriter().use { writer2 ->
                val init1 = writer1.initWithFiles(modelFiles)
                val init2 = writer2.initWithFiles(modelFiles)

                assertThat(init1).isTrue()
                assertThat(init2).isTrue()

                assertThat(writer1.processText("first instance text")).isNotNull()
                assertThat(writer2.processText("second instance text")).isNotNull()
            }
        }
    }

    private data class PunctuationModelFiles(
        val modelPath: String,
        val vocabPath: String,
    )

    private fun NativePunctuationWriter.initWithFiles(files: PunctuationModelFiles): Boolean {
        return initialize(files.modelPath, files.vocabPath)
    }

    private suspend fun preparePunctuationModelFiles(): PunctuationModelFiles = coroutineScope {
        val outDir = tempDirectory.newFolder()
        val modelOp = async(Dispatchers.IO) {
            fileProvider.convertToFile("punctuation/model.int8.onnx", outDir).absolutePath
        }
        val vocabOp = async(Dispatchers.IO) {
            fileProvider.convertToFile("punctuation/bpe.vocab", outDir).absolutePath
        }
        PunctuationModelFiles(
            modelPath = modelOp.await(),
            vocabPath = vocabOp.await(),
        )
    }
}
