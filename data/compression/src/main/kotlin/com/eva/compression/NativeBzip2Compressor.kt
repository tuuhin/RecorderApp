package com.eva.compression

import com.eva.compression.exceptions.NativeCompressionException
import okio.Path

object NativeBzip2Compressor {

    fun compress(srcPath: Path, destPath: Path) {
        compressBzip2(inputPath = srcPath.toFile().absolutePath, outputPath = destPath.toString())
    }

    fun decompress(srcPath: Path, destPath: Path) {
        decompressBzip2(inputPath = srcPath.toFile().absolutePath, outputPath = destPath.toString())
    }

    @Throws(NativeCompressionException::class)
    private external fun compressBzip2(inputPath: String, outputPath: String): Boolean

    @Throws(NativeCompressionException::class)
    private external fun decompressBzip2(inputPath: String, outputPath: String): Boolean

    init {
        System.loadLibrary("bzip2_compression")
    }
}
