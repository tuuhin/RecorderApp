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
class FlacFileEncoderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    lateinit var flacFile: File

    @BeforeTest
    fun setup() {
        flacFile = tempFolder.newFile()
    }

    @Test
    fun encodes_interleaved_pcm_to_flac_file() {
        val pcm = ShortArray(48_000) { index -> (index % Short.MAX_VALUE).toShort() }
        FlacFileEncoder().use { encoder ->
            encoder.open(flacFile, sampleRate = 48_000, channels = 1)
            encoder.write(pcm)
            encoder.finish()
        }

        assertThat(flacFile).isFile()
        assertThat(flacFile.length()).isGreaterThan(0)

        val bytes = flacFile.inputStream().use { input -> input.readBytes() }
        assertThat(String(bytes, 0, 4, Charsets.US_ASCII)).isEqualTo("fLaC")

        // STREAMINFO is the first metadata block: 4-byte block header at 4, block at 8.
        // After the block and frame sizes (10 bytes), the packed 64-bit field at file
        // offset 18 holds the sample rate (20 bits), channel count (3 bits), bits per
        // sample (5 bits) and total samples (36 bits).
        val packed = ((bytes[18].toLong() and 0xFF) shl 56) or
            ((bytes[19].toLong() and 0xFF) shl 48) or
            ((bytes[20].toLong() and 0xFF) shl 40) or
            ((bytes[21].toLong() and 0xFF) shl 32) or
            ((bytes[22].toLong() and 0xFF) shl 24) or
            ((bytes[23].toLong() and 0xFF) shl 16) or
            ((bytes[24].toLong() and 0xFF) shl 8) or
            (bytes[25].toLong() and 0xFF)

        assertThat(((packed ushr 44) and 0xFFFFF)).isEqualTo(48_000L)
        assertThat((((packed ushr 41) and 0x7) + 1)).isEqualTo(1L)
        assertThat((((packed ushr 36) and 0x1F) + 1)).isEqualTo(16L)
        assertThat((packed and ((1L shl 36) - 1))).isEqualTo(pcm.size.toLong())
    }

    @Test
    fun ensures_abort_delete_incomplete_file() {

        FlacFileEncoder().use { encoder ->
            encoder.open(flacFile, sampleRate = 48_000, channels = 1)
            encoder.write(shortArrayOf(1, 2, 3))
            encoder.abort()
        }
        assertThat(flacFile.exists()).isFalse()
    }

    @Test
    fun ensures_abort_after_finish_keeps_the_file() {
        FlacFileEncoder().use { encoder ->
            encoder.open(flacFile, sampleRate = 48_000, channels = 1)
            encoder.write(shortArrayOf(1, 2, 3))
            encoder.finish()
            encoder.abort()
        }
        assertThat(flacFile).isFile()
    }

    @Test
    fun rejects_writes_after_abort() {
        FlacFileEncoder().use { encoder ->
            encoder.open(flacFile, sampleRate = 48_000, channels = 1)
            encoder.abort()
            assertFailsWith<IllegalStateException> { encoder.write(shortArrayOf(1, 2, 3)) }
        }
    }

    @Test
    fun close_is_idempotent_and_safe_without_open() {
        val encoder = FlacFileEncoder()
        encoder.close()
        encoder.close()
        assertFailsWith<InvalidHandleResultException> { encoder.write(shortArrayOf(1, 2, 3)) }
    }
}
