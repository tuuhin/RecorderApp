package com.eva.compression

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isLessThan
import assertk.assertions.isNotEmpty
import assertk.assertions.isNotNull
import com.eva.compression.exceptions.NativeCompressionException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import okio.Path.Companion.toOkioPath
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BZip2CompressionTest {

    @get:Rule
    val tempDirectory = TemporaryFolder()

    @AfterTest
    fun tearDown() {
        tempDirectory.delete()
    }

    @Test
    fun compress_and_decompress_text_file() {
        val input = tempDirectory.newFile("input.txt")
        val compressed = tempDirectory.root.resolve("input.txt.bz2")
        val output = tempDirectory.root.resolve("output.txt")

        val content = """
            Hello from BZip2.
            This is a compression test.
            Native compression should preserve this content exactly.
        """.trimIndent()

        input.writeText(content)

        NativeBzip2Compressor.compress(input.toOkioPath(), compressed.toOkioPath())
        NativeBzip2Compressor.decompress(compressed.toOkioPath(), output.toOkioPath())

        assertThat(output.readText()).isEqualTo(content)
    }

    @Test
    fun compress_and_decompress_binary_data() {
        val input = tempDirectory.newFile("input.bin")
        val compressed = tempDirectory.root.resolve("input.bin.bz2")
        val output = tempDirectory.root.resolve("output.bin")

        val data = ByteArray(10_000) { index -> (index % 256).toByte() }

        input.writeBytes(data)

        NativeBzip2Compressor.compress(input.toOkioPath(), compressed.toOkioPath())
        NativeBzip2Compressor.decompress(compressed.toOkioPath(), output.toOkioPath())

        assertThat(output.readBytes())
            .isEqualTo(data)
    }

    @Test
    fun compress_and_decompress_empty_file() {
        val input = tempDirectory.newFile("empty.txt")
        val compressed = tempDirectory.root.resolve("empty.txt.bz2")
        val output = tempDirectory.root.resolve("output.txt")

        input.writeBytes(ByteArray(0))

        NativeBzip2Compressor.compress(input.toOkioPath(), compressed.toOkioPath())
        NativeBzip2Compressor.decompress(compressed.toOkioPath(), output.toOkioPath())

        assertThat(output.length())
            .isEqualTo(0)
    }

    @Test
    fun compress_and_decompress_large_file() {
        val input = tempDirectory.newFile("large.bin")
        val compressed = tempDirectory.root.resolve("large.bin.bz2")
        val output = tempDirectory.root.resolve("output.bin")

        // 100 Mb file
        val data = ByteArray(5 * 1024 * 1024) { index ->
            when (index % 4) {
                0 -> 0
                1 -> 1
                2 -> 2
                else -> 3
            }.toByte()
        }

        input.writeBytes(data)

        NativeBzip2Compressor.compress(input.toOkioPath(), compressed.toOkioPath())

        NativeBzip2Compressor.decompress(compressed.toOkioPath(), output.toOkioPath())

        assertThat(output.readBytes())
            .isEqualTo(data)
    }

    @Test
    fun compressed_file_is_smaller_for_highly_repetitive_data() {
        val input = tempDirectory.newFile("repetitive.txt")
        val compressed = tempDirectory.root.resolve("repetitive.txt.bz2")

        val content = "The quick brown fox jumps over the lazy dog.\n"
            .repeat(100_000)

        input.writeText(content)

        NativeBzip2Compressor.compress(
            input.toOkioPath(),
            compressed.toOkioPath(),
        )

        assertThat(compressed.length())
            .isLessThan(input.length())
    }

    @Test
    fun compress_and_decompress_unicode_text() {
        val input = tempDirectory.newFile("unicode.txt")
        val compressed = tempDirectory.root.resolve("unicode.txt.bz2")
        val output = tempDirectory.root.resolve("output.txt")

        val content = """
            Hello
            नमस्ते
            বাংলা
            日本語
            한국어
            Привет
            مرحبا
        """.trimIndent()

        input.writeText(
            content,
            Charsets.UTF_8,
        )

        NativeBzip2Compressor.compress(
            input.toOkioPath(),
            compressed.toOkioPath(),
        )

        NativeBzip2Compressor.decompress(
            compressed.toOkioPath(),
            output.toOkioPath(),
        )

        assertThat(output.readBytes())
            .isEqualTo(input.readBytes())
    }

    @Test
    fun compress_throws_when_input_does_not_exist() {
        val input = tempDirectory.root
            .resolve("does-not-exist.txt")

        val output = tempDirectory.root
            .resolve("output.bz2")

        val exception = assertFailsWith<NativeCompressionException> {
            NativeBzip2Compressor.compress(
                input.toOkioPath(),
                output.toOkioPath(),
            )
        }

        assertThat(exception.message)
            .isNotNull()
            .isNotEmpty()
    }

    @Test
    fun decompress_throws_for_invalid_bzip2_file() {
        val input = tempDirectory.newFile("invalid.bz2")
        val output = tempDirectory.root.resolve("output.txt")

        input.writeText("This is not a valid BZip2 stream")

        val exception = assertFailsWith<NativeCompressionException> {
            NativeBzip2Compressor.decompress(
                input.toOkioPath(),
                output.toOkioPath(),
            )
        }

        assertThat(exception.message)
            .isNotNull()
            .isNotEmpty()
    }

    @Test
    fun decompress_throws_for_corrupted_bzip2() {
        val input = tempDirectory.newFile("input.txt")
        val compressed = tempDirectory.root.resolve("input.bz2")
        val corrupted = tempDirectory.root.resolve("corrupted.bz2")
        val output = tempDirectory.root.resolve("output.txt")

        input.writeText(
            "This content will be corrupted."
                .repeat(1000),
        )

        NativeBzip2Compressor.compress(
            input.toOkioPath(),
            compressed.toOkioPath(),
        )

        val bytes = compressed.readBytes()

        // Let's do some mischief.
        val middle = bytes.size / 2

        bytes[middle] = (
            bytes[middle].toInt() xor 0xFF
            ).toByte()

        corrupted.writeBytes(bytes)

        assertFailsWith<NativeCompressionException> {
            NativeBzip2Compressor.decompress(
                corrupted.toOkioPath(),
                output.toOkioPath(),
            )
        }
    }

    @Test
    fun round_trip_preserves_exact_bytes() {
        val input = tempDirectory.newFile("input.bin")
        val compressed = tempDirectory.root.resolve("input.bz2")
        val output = tempDirectory.root.resolve("output.bin")

        val original = ByteArray(1_000_000) { index ->
            ((index * 31 + 17) and 0xFF).toByte()
        }

        input.writeBytes(original)

        NativeBzip2Compressor.compress(
            input.toOkioPath(),
            compressed.toOkioPath(),
        )

        NativeBzip2Compressor.decompress(
            compressed.toOkioPath(),
            output.toOkioPath(),
        )

        assertThat(output.readBytes()).isEqualTo(original)
    }
}
