package com.eva.recordings.data.provider

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import androidx.core.net.toUri
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.recordings.domain.models.IncomingAudioFile
import com.eva.recordings.domain.provider.IncomingAudioResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class IncomingAudioResolverImpl(
    private val context: Context,
    private val analyticsManager: AnalyticsManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : MediaStoreAudioIdLookup(context, ioDispatcher), IncomingAudioResolver {

    override suspend fun resolve(uri: String): IncomingAudioFile = withContext(ioDispatcher) {
        val parsedUri = uri.toUri()
        val audioId = findAudioId(parsedUri)

        val resolved = when {
            audioId != null -> IncomingAudioFile.MediaStoreFile(audioId)
            isContentReadable(parsedUri) -> IncomingAudioFile.Unindexed(parsedUri.toString())
            else -> IncomingAudioFile.Unavailable
        }
        if (resolved !is IncomingAudioFile.Unavailable) {
            analyticsManager.track(
                AnalyticsEvent.ExternalAudioPlay,
                mapOf(AnalyticsProperty.Source to "external_intent"),
            )
        }
        Log.d(TAG, "RESOLVED $parsedUri TO $resolved")
        resolved
    }

    private suspend fun findAudioId(uri: Uri): Long? {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null

        // attempt to open it via content uri, document id and display name
        return tryWithBlock("content-uri", uri) { findFromContentUri(uri) }
            ?: tryWithBlock("document", uri) { findAudioIdFromDocument(uri) }
            ?: tryWithBlock("display-name", uri) { findAudioIdFromDisplayInfo(uri) }
    }

    private suspend fun findAudioIdFromDocument(uri: Uri): Long? {
        if (!DocumentsContract.isDocumentUri(context, uri)) return null

        val documentId = DocumentsContract.getDocumentId(uri)
        // media documents expose ids like "audio:123", everything else is a file path
        AudioDocumentIds.audioIdFromMediaDocumentId(documentId)
            ?.let { findAudioById(it) }
            ?.let { return it }

        val filePath = AudioDocumentIds.filePathFromDocument(
            authority = uri.authority,
            documentId = documentId,
            primaryStorageRoot = primaryStorageRoot,
        ) ?: return null

        return findFromPath(filePath)
    }

    private suspend fun findAudioIdFromDisplayInfo(uri: Uri): Long? {
        val projection = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val displayInfo = context.contentResolver.query(uri, projection, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null

            val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
            val displayName = if (nameColumn >= 0) cursor.getStringOrNull(nameColumn) else null
            val size = if (sizeColumn >= 0) cursor.getLongOrNull(sizeColumn) else null

            displayName?.let { it to size }
        } ?: return null
        return findAudioIdByDisplayNameAndSize(displayInfo.first, displayInfo.second)
    }

    private fun isContentReadable(uri: Uri): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { true } ?: false
    } catch (e: Exception) {
        Log.w(TAG, "CANNOT READ CONTENT FOR: $uri", e)
        false
    }

    private inline fun tryWithBlock(name: String, uri: Uri, block: () -> Long?): Long? = try {
        val result = block()
        if (result != null) Log.d(TAG, "STRATEGY $name FOR $uri RESOLVED TO $result")
        result
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w(TAG, "STRATEGY $name FAILED FOR $uri", e)
        null
    }

    private val primaryStorageRoot: String
        @Suppress("DEPRECATION")
        get() = Environment.getExternalStorageDirectory().absolutePath

    companion object {
        private const val TAG = "INCOMING_AUDIO_RESOLVER"
    }
}
