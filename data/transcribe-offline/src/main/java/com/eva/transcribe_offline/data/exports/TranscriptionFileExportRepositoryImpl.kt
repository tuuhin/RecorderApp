package com.eva.transcribe_offline.data.exports

import android.content.Context
import android.util.Log
import androidx.core.content.FileProvider
import com.eva.transcribe_offline.domain.exports.TranscriptionExportRepository
import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class TranscriptionFileExportRepositoryImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : TranscriptionExportRepository {

    private val filesDirectory: File by lazy { File(context.cacheDir, "transcripts").apply(File::mkdirs) }

    override suspend fun invoke(
        transcription: TranscriptionModel,
        format: TranscriptionExportFormat,
        fileName: String,
    ): String? {
        val baseName = sanitizeFileName(fileName, format)
        val file = File(filesDirectory, "$baseName.${format.extension}")

        return try {
            val content = withContext(Dispatchers.Default) {
                TranscriptionExportFormatter.format(transcription.blocks, format)
            }
            if (content.isBlank()) {
                Log.e(TAG, "EMPTY FILE CONTENT")
                return null
            }

            withContext(ioDispatcher) {
                file.outputStream().bufferedWriter().use { writer ->
                    writer.write(content)
                }
                file.getURIFromFile()
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                if (file.exists()) file.delete()
            }
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun sanitizeFileName(name: String, format: TranscriptionExportFormat): String {
        val extensionSuffix = ".${format.extension}"
        val cleaned = name
            .trim()
            .replace(INVALID_FILE_NAME_CHARS, "_")
            .let { value ->
                if (!value.endsWith(extensionSuffix, ignoreCase = true)) value
                else value.dropLast(extensionSuffix.length)
            }
            .trim('.', ' ')
        return cleaned.ifEmpty { "transcription" }
    }

    private fun File.getURIFromFile(): String {
        val contentURI = FileProvider.getUriForFile(context, "${context.packageName}.provider", this)
        return contentURI.toString()
    }

    companion object {
        private const val TAG = "TRANSCRIPTION_EXPORTER"
        private val INVALID_FILE_NAME_CHARS = Regex("""[\\/:*?"<>|\p{Cntrl}]""")
    }
}
