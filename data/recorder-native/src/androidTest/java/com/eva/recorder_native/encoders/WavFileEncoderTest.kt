package com.eva.recorder_native.encoders

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isFile
import assertk.assertions.isGreaterThan
import com.eva.recorder_native.exception.InvalidHandleResultException
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.assertFailsWith
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WavFileEncoderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    lateinit var wavFile: File

    @BeforeTest
    fun setup() {
        wavFile = tempFolder.newFile()
    }

    @Test
    fun encodes_interleaved_pcm_to_wav_file() {
        val pcm = ShortArray(48_000) { index -> (index % Short.MAX_VALUE).toShort() }
        WavFileEncoder().use { encoder ->
            encoder.open(wavFile, sampleRate = 48_000, channels = 1)
            encoder.write(pcm)
            encoder.finish()
        }

        assertThat(wavFile).isFile()
        assertThat(wavFile.length()).isGreaterThan(44)

        val bytes = wavFile.inputStream().use { input -> input.readBytes() }
        assertThat(String(bytes, 0, 4, Charsets.US_ASCII)).isEqualTo("RIFF")
        assertThat(String(bytes, 8, 4, Charsets.US_ASCII)).isEqualTo("WAVE")
        assertThat(String(bytes, 36, 4, Charsets.US_ASCII)).isEqualTo("data")

        fun u32LE(at: Int) = (bytes[at].toLong() and 0xFF) or
            ((bytes[at + 1].toLong() and 0xFF) shl 8) or
            ((bytes[at + 2].toLong() and 0xFF) shl 16) or
            ((bytes[at + 3].toLong() and 0xFF) shl 24)

        fun u16LE(at: Int) = (bytes[at].toLong() and 0xFF) or
            ((bytes[at + 1].toLong() and 0xFF) shl 8)

        assertThat(u32LE(40)).isEqualTo(pcm.size * 2L)
        assertThat(bytes.size).isEqualTo(44 + pcm.size * 2)

        assertThat(u16LE(20)).isEqualTo(1L) // integer PCM
        assertThat(u16LE(22)).isEqualTo(1L) // channels
        assertThat(u32LE(24)).isEqualTo(48_000L) // sample rate
        assertThat(u32LE(28)).isEqualTo(48_000L * 2) // byte rate
        assertThat(u16LE(32)).isEqualTo(2L) // block align
        assertThat(u16LE(34)).isEqualTo(16L) // bits per sample
    }

    @Test
    fun ensures_abort_delete_incomplete_file() {
        WavFileEncoder().use { encoder ->
            encoder.open(wavFile, sampleRate = 48_000, channels = 1)
            encoder.write(shortArrayOf(1, 2, 3))
            encoder.abort()
        }
        assertThat(wavFile.exists()).isFalse()
    }

    @Test
    fun ensures_abort_after_finish_keeps_the_file() {
        WavFileEncoder().use { encoder ->
            encoder.open(wavFile, sampleRate = 48_000, channels = 1)
            encoder.write(shortArrayOf(1, 2, 3))
            encoder.finish()
            encoder.abort()
        }
        assertThat(wavFile).isFile()
    }

    @Test
    fun rejects_writes_after_abort() {
        WavFileEncoder().use { encoder ->
            encoder.open(wavFile, sampleRate = 48_000, channels = 1)
            encoder.abort()
            assertFailsWith<IllegalStateException> { encoder.write(shortArrayOf(1, 2, 3)) }
        }
    }

    @Test
    fun close_is_idempotent_and_safe_without_open() {
        val encoder = WavFileEncoder()
        encoder.close()
        encoder.close()
        assertFailsWith<InvalidHandleResultException> { encoder.write(shortArrayOf(1, 2, 3)) }
    }
}
