package com.eva.recordings.data.provider

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.core.database.getIntOrNull
import androidx.core.os.bundleOf
import com.eva.recordings.data.wrapper.RecordingsConstants
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal abstract class MediaStoreAudioIdLookup(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) {

    private val hasTrashedColumn: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    private val projection: Array<String>
        get() = buildList {
            add(MediaStore.Audio.AudioColumns._ID)
            add(MediaStore.Audio.AudioColumns.MIME_TYPE)
            add(MediaStore.Audio.AudioColumns.IS_PENDING)
            if (hasTrashedColumn) add(MediaStore.Audio.AudioColumns.IS_TRASHED)
        }.toTypedArray()

    suspend fun findFromContentUri(uri: Uri): Long? {
        if (!AudioDocumentIds.isMediaStoreBackedAuthority(uri.authority)) return null
        return queryValidIds(uri = uri).singleOrNull()
    }

    suspend fun findAudioById(audioId: Long): Long? {
        if (audioId <= 0L) return null
        val uri = ContentUris.withAppendedId(RecordingsConstants.AUDIO_VOLUME_URI, audioId)
        return queryValidIds(uri = uri).singleOrNull()
    }

    suspend fun findFromPath(path: String?): Long? {
        if (path.isNullOrBlank()) return null
        val normalizedPath = AudioDocumentIds.normalizeStoragePath(path)
        val dataColumn = MediaStore.Audio.AudioColumns.DATA

        val bundle = bundleOf()
        bundle.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, " $dataColumn = ? OR $dataColumn = ?")
        bundle.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf(path, normalizedPath))

        return queryValidIds(uri = RecordingsConstants.AUDIO_VOLUME_URI, bundle).singleOrNull()
    }

    suspend fun findAudioIdByDisplayNameAndSize(displayName: String, size: Long?): Long? {
        if (displayName.isBlank() || size == null || size <= 0L) return null

        val bundle = bundleOf()
        bundle.putString(
            ContentResolver.QUERY_ARG_SQL_SELECTION,
            "${MediaStore.Audio.AudioColumns.DISPLAY_NAME} = ? AND ${MediaStore.Audio.AudioColumns.SIZE} = ?",
        )
        bundle.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf(displayName, size.toString()))

        return queryValidIds(uri = RecordingsConstants.AUDIO_VOLUME_URI, bundle).singleOrNull()
    }

    private suspend fun queryValidIds(
        uri: Uri,
        selectionArgs: Bundle = bundleOf(),
    ): List<Long> = withContext(ioDispatcher) {
        context.contentResolver.query(uri, projection, selectionArgs, null)
            ?.use { cursor ->

                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns._ID)
                val mimeColumn = cursor.getColumnIndex(MediaStore.Audio.AudioColumns.MIME_TYPE)
                val pendingColumn = cursor.getColumnIndex(MediaStore.Audio.AudioColumns.IS_PENDING)
                val trashedColumn = cursor.getColumnIndex(MediaStore.Audio.AudioColumns.IS_TRASHED)

                buildList {
                    while (cursor.moveToNext()) {
                        currentCoroutineContext().ensureActive()
                        val mimeType = if (mimeColumn >= 0) cursor.getString(mimeColumn) else null
                        if (mimeType?.startsWith("audio/") != true) continue

                        val isPending = if (pendingColumn >= 0) cursor.getIntOrNull(pendingColumn) else null
                        if (isPending == 1) continue

                        val isTrashed = if (trashedColumn >= 0) cursor.getIntOrNull(trashedColumn) else null
                        if (isTrashed == 1) continue
                        add(cursor.getLong(idColumn))
                    }
                }
            } ?: emptyList()
    }
}

