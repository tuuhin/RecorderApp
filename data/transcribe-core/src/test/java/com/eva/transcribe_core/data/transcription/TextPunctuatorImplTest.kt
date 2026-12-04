package com.eva.transcribe_core.data.transcription

import java.io.File
import kotlin.test.assertFalse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class TextPunctuatorImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `given missing directory then initialization fails`() = runTest {
        val punctuator = createPunctuator()

        val initialized = punctuator.initializeFromDirectory(
            File(tempFolder.root, "missing").path,
        )

        assertFalse(initialized)
    }

    @Test
    fun `given directory without model then initialization fails`() = runTest {
        val directory = tempFolder.newFolder("punctuation")
        File(directory, "bpe.vocab").writeText("stub")

        val punctuator = createPunctuator()

        assertFalse(punctuator.initializeFromDirectory(directory.path))
    }

    @Test
    fun `given directory without vocab then initialization fails`() = runTest {
        val directory = tempFolder.newFolder("punctuation")
        File(directory, "model.int8.onnx").writeText("stub")

        val punctuator = createPunctuator()

        assertFalse(punctuator.initializeFromDirectory(directory.path))
    }

    private fun createPunctuator() = TextPunctuatorImpl(
        ioDispatcher = UnconfinedTestDispatcher(),
    )
}
