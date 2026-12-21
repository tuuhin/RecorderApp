package com.eva.interactions.data.file_saver

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import com.eva.interactions.domain.file_saver.RecordingFolderSaver
import com.eva.recordings.domain.models.RecordedVoiceModel
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class RecordingFolderSaverImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : RecordingFolderSaver {

    override suspend fun saveAudioFilesToFolder(
        collection: List<RecordedVoiceModel>,
        folderUri: String,
    ): Result<Unit> = withContext(ioDispatcher) {

        if (collection.isEmpty()) return@withContext Result.failure(IllegalArgumentException("No recordings provided which can be shared"))
        val createdDocuments = mutableListOf<Uri>()
        try {
            // selected folder uri
            val treeUri = folderUri.toUri()
            val parentId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentURI = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId)

            for (recording in collection) {
                ensureActive()
                val destinationUri = createDestinationDocument(
                    recording = recording,
                    treeUri = treeUri,
                    parentId = parentId,
                    parentDocumentUri = parentURI,
                )
                copyRecordingToFolder(recording, destinationUri)
                createdDocuments += destinationUri
            }

            Result.success(Unit)
        } catch (e: Exception) {
            withContext(NonCancellable) {
                for (documentUri in createdDocuments.asReversed()) {
                    ensureActive()
                    try {
                        DocumentsContract.deleteDocument(context.contentResolver, documentUri)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.w(TAG, "FAILED TO DELETE DOCUMENT URIS")
                    }
                }
            }
            if (e is CancellationException) throw e
            Log.e(TAG, "FAILED TO SAVE RECORDINGS", e)
            Result.failure(e)
        }
    }

    private suspend fun createDestinationDocument(
        recording: RecordedVoiceModel,
        treeUri: Uri,
        parentId: String,
        parentDocumentUri: Uri,
    ): Uri {
        val sourceUri = recording.fileUri.toUri()
        val mimeType = recording.mimeType
            .takeIf(String::isNotBlank)
            ?: context.contentResolver.getType(sourceUri)
            ?: "application/octet-stream"

        val baseName = sanitizeExportFileName(recording.displayName.ifBlank { recording.title })

        // a loop to check if the file display exists if yes infer a suffix
        var displayName = baseName
        var suffix = 1
        while (destinationDocumentExists(treeUri, parentId, displayName)) {
            currentCoroutineContext().ensureActive()
            displayName = appendExportFileSuffix(baseName, suffix)
            suffix++
        }
        // create the document id
        return DocumentsContract.createDocument(context.contentResolver, parentDocumentUri, mimeType, displayName)
            ?: throw IOException("Unable to create destination file for $displayName")
    }

    private suspend fun destinationDocumentExists(treeUri: Uri, parentId: String, displayName: String): Boolean {

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val signal = CancellationSignal()

        return withContext(ioDispatcher) {
            try {
                context.contentResolver.query(childrenUri, projection, bundleOf(), signal)?.use { cursor ->
                    val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (nameColumn < 0) return@use false

                    while (cursor.moveToNext()) {
                        currentCoroutineContext().ensureActive()
                        if (cursor.getString(nameColumn) == displayName) return@use true
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    signal.cancel()
                    throw e
                }
                Log.w(TAG, "UNABLE TO CHECK DESTINATION FILE NAME", e)
            }
            return@withContext false
        }
    }

    private fun copyRecordingToFolder(
        recording: RecordedVoiceModel,
        destinationUri: Uri,
    ) {
        val sourceUri = recording.fileUri.toUri()

        try {
            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: throw IOException("Unable to open recording: ${recording.fileUri}")

            inputStream.use { source ->
                val outputStream = context.contentResolver.openOutputStream(destinationUri, "w")
                    ?: throw IOException("Unable to open destination file: $destinationUri")
                outputStream.use { destination -> source.copyTo(destination) }
            }
        } catch (e: Exception) {
            try {
                DocumentsContract.deleteDocument(context.contentResolver, destinationUri)
            } catch (e: Exception) {
                Log.w(TAG, "FAILED TO COPY CONTENT TO THE DESTINATION URIS")
            }
            throw e
        }
    }

    companion object {
        private const val TAG = "RecordingFolderSaver"
    }
}
