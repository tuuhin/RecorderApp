package com.eva.archiver

import com.eva.compression.NativeBzip2Compressor
import java.io.File
import okio.Path.Companion.toPath

object TarBZ2Extractor {

    private val archiver: NativeTarArchiver by lazy { NativeTarArchiver() }

    fun extractFrom(archiveFilePath: String, outputDirectory: String, onProgress: ((Float) -> Unit)? = null) =
        runCatching {

            val archive = File(archiveFilePath)
            if (!archive.isFile || !archive.exists()) throw IllegalArgumentException("File missing")

            val outputDir = File(outputDirectory)

            if (!outputDir.isDirectory && !outputDir.mkdirs())
                throw IllegalStateException("Failed to create output directory: $outputDirectory")

            val intermediateTar = File.createTempFile(".tmp-tar-", ".tar", outputDir)

            try {
                NativeBzip2Compressor.decompress(
                    srcPath = archive.absolutePath.toPath(),
                    destPath = intermediateTar.absolutePath.toPath(),
                )

                archiver.extractTar(
                    srcPath = intermediateTar.absolutePath.toPath(),
                    destPath = outputDir.absolutePath.toPath(),
                    onProgress = onProgress,
                ).getOrThrow()
            } finally {
                intermediateTar.delete()
            }
        }
}
