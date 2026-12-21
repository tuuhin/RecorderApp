package com.eva.interactions

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.eva.interactions.data.file_saver.RecordingFolderSaverImpl
import com.eva.interactions.testing.TestDocumentsProvider
import com.eva.recordings.domain.models.RecordedVoiceModel
import java.io.File
import java.time.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.toKotlinLocalDateTime
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ShareRecordingsFolderSaveTest {

    private lateinit var context: Context
    private lateinit var folderSaver: RecordingFolderSaverImpl
    private var sourceFileCounter = 0

    private val documentAuthority: String
        get() = "${context.packageName}.documents"

    @BeforeTest
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        folderSaver = RecordingFolderSaverImpl(context)
        clearDestinationFolder()
    }

    @AfterTest
    fun tearDown() {
        clearDestinationFolder()
        File(context.cacheDir, SOURCE_DIRECTORY).deleteRecursively()
    }

    @Test
    fun saveMultipleRecordingsCopiesTheirContentsIntoDestinationFolder() = runTest {
        val first = createRecording("first.m4a", "first recording")
        val second = createRecording("second.mp3", "second recording")

        val result = folderSaver.saveAudioFilesToFolder(
            collection = listOf(first, second),
            folderUri = destinationFolderUri().toString(),
        )
        advanceUntilIdle()

        assertThat(result.isSuccess).isTrue()
        assertThat(readDestinationFile(first.displayName)).isEqualTo("first recording")
        assertThat(readDestinationFile(second.displayName)).isEqualTo("second recording")
    }

    @Test
    fun saveRecordingKeepsExistingFileAndAddsUniqueSuffixOnNameCollision() = runTest {
        val rootDocumentUri = DocumentsContract.buildDocumentUri(documentAuthority, TestDocumentsProvider.ROOT_ID)
        val existingUri = requireNotNull(
            DocumentsContract.createDocument(
                context.contentResolver,
                rootDocumentUri,
                "audio/mp4",
                "voice.m4a",
            ),
        )
        context.contentResolver.openOutputStream(existingUri)?.use { stream ->
            stream.write("existing file".toByteArray())
        }

        val recording = createRecording("voice.m4a", "new recording")

        val result = folderSaver.saveAudioFilesToFolder(
            collection = listOf(recording),
            folderUri = destinationFolderUri().toString(),
        )

        advanceUntilIdle()
        assertThat(result.isSuccess).isTrue()
        assertThat(readDestinationFile("voice.m4a")).isEqualTo("existing file")
        assertThat(readDestinationFile("voice (1).m4a")).isEqualTo("new recording")
    }

    @Test
    fun saveRecordingsResolvesNameCollisionsInListOrder() = runTest {
        val first = createRecording("voice.m4a", "first recording")
        val second = createRecording("voice.m4a", "second recording")
        val third = createRecording("voice.m4a", "third recording")

        val result = folderSaver.saveAudioFilesToFolder(
            collection = listOf(first, second, third),
            folderUri = destinationFolderUri().toString(),
        )
        advanceUntilIdle()

        assertThat(result.isSuccess).isTrue()
        assertThat(readDestinationFile("voice.m4a")).isEqualTo("first recording")
        assertThat(readDestinationFile("voice (1).m4a")).isEqualTo("second recording")
        assertThat(readDestinationFile("voice (2).m4a")).isEqualTo("third recording")
    }

    @Test
    fun saveRecordingReturnsErrorAndLeavesNoFileWhenSourceIsMissing() = runTest {
        val file = writeSourceFile("missing.m4a", "missing")
        val missingUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file,
        )
        file.delete()
        val recording = recordingModel(missingUri, "missing.m4a", "audio/mp4")

        val result = folderSaver.saveAudioFilesToFolder(
            collection = listOf(recording),
            folderUri = destinationFolderUri().toString(),
        )
        advanceUntilIdle()

        assertThat(result.isFailure).isTrue()
        assertThat(listDestinationFiles()).isEmpty()
    }

    @Test
    fun saveRecordingRollsBackPreviouslyCopiedFilesWhenLaterRecordingFails() = runTest {
        val first = createRecording("first.m4a", "first recording")
        val missingFile = writeSourceFile("missing.m4a", "missing")
        val missingUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            missingFile,
        )
        missingFile.delete()
        val missing = recordingModel(missingUri, "missing.m4a", "audio/mp4")

        val result = folderSaver.saveAudioFilesToFolder(
            collection = listOf(first, missing),
            folderUri = destinationFolderUri().toString(),
        )
        advanceUntilIdle()

        assertThat(result.isFailure).isTrue()
        assertThat(listDestinationFiles()).isEmpty()
    }

    private fun createRecording(displayName: String, content: String): RecordedVoiceModel {
        val sourceFile = writeSourceFile("${sourceFileCounter++}_$displayName", content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", sourceFile)
        val mimeType = if (displayName.endsWith(".mp3")) "audio/mpeg" else "audio/mp4"
        return recordingModel(uri, displayName, mimeType)
    }

    private fun recordingModel(
        uri: Uri,
        displayName: String,
        mimeType: String,
    ) = RecordedVoiceModel(
        id = displayName.hashCode().toLong(),
        title = displayName.substringBeforeLast('.', displayName),
        displayName = displayName,
        mimeType = mimeType,
        modifiedAt = LocalDateTime.now().toKotlinLocalDateTime(),
        recordedAt = LocalDateTime.now().toKotlinLocalDateTime(),
        fileUri = uri.toString(),
    )

    private fun writeSourceFile(displayName: String, content: String): File {
        val directory = File(context.cacheDir, SOURCE_DIRECTORY).apply { mkdirs() }
        return File(directory, displayName).apply { writeText(content) }
    }

    private fun destinationFolderUri(): Uri =
        DocumentsContract.buildTreeDocumentUri(documentAuthority, TestDocumentsProvider.ROOT_ID)

    private fun readDestinationFile(displayName: String): String {
        val uri = DocumentsContract.buildDocumentUri(documentAuthority, displayName)
        return requireNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use {
            it.readText()
        }
    }

    private fun listDestinationFiles(): List<String> {
        val treeUri = destinationFolderUri()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            TestDocumentsProvider.ROOT_ID,
        )
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    cursor.getString(0)?.let(::add)
                }
            }
        } ?: emptyList()
    }

    private fun clearDestinationFolder() {
        val treeUri = destinationFolderUri()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            TestDocumentsProvider.ROOT_ID,
        )
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val documentIds = context.contentResolver.query(childrenUri, projection, null, null, null)
            ?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            } ?: emptyList()

        documentIds.forEach { documentId ->
            DocumentsContract.deleteDocument(
                context.contentResolver,
                DocumentsContract.buildDocumentUri(documentAuthority, documentId),
            )
        }
    }

    companion object {
        private const val SOURCE_DIRECTORY = "share_export_sources"
    }
}
