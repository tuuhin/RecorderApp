package com.eva.recordings.data.provider

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import androidx.core.net.toUri
import com.eva.foundation.result.Resource
import com.eva.foundation.time.toLocalDateTime
import com.eva.recordings.BuildConfig
import com.eva.recordings.data.utils.evaluateWithTimeRead
import com.eva.recordings.data.wrapper.RecordingsConstants
import com.eva.recordings.data.wrapper.RecordingsContentResolverWrapper
import com.eva.recordings.domain.exceptions.InvalidAudioFileIdException
import com.eva.recordings.domain.models.AudioFileModel
import com.eva.recordings.domain.provider.AudioInfoExtractor
import com.eva.recordings.domain.provider.PlayerFileProvider
import com.eva.recordings.domain.provider.ResourcedDetailedRecordingModel
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime

internal class PlayerFileProviderImpl(
    private val context: Context,
    private val extractor: AudioInfoExtractor,
    timeZoneContext: TimeZoneContext,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : RecordingsContentResolverWrapper(context, ioDispatcher, timeZoneContext), PlayerFileProvider {

    private val _projection: Array<String>
        get() = arrayOf(
            MediaStore.Audio.AudioColumns._ID,
            MediaStore.Audio.AudioColumns.TITLE,
            MediaStore.Audio.AudioColumns.DISPLAY_NAME,
            MediaStore.Audio.AudioColumns.SIZE,
            MediaStore.Audio.AudioColumns.DURATION,
            MediaStore.Audio.AudioColumns.DATE_MODIFIED,
            MediaStore.Audio.AudioColumns.DATA,
            MediaStore.Audio.AudioColumns.MIME_TYPE,
        )

    override suspend fun providesAudioFileUri(audioId: Long): Result<String> {
        return withContext(ioDispatcher) {
            try {
                val contentURI =
                    ContentUris.withAppendedId(RecordingsConstants.AUDIO_VOLUME_URI, audioId)
                contentResolver.query(contentURI, arrayOf(MediaStore.MediaColumns._ID), null, null)
                    ?.use { cursor ->
                        if (cursor.count > 0) Result.success(contentURI.toString())
                        else return@withContext Result.failure(InvalidAudioFileIdException())
                    } ?: return@withContext Result.failure(InvalidAudioFileIdException())
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Result.failure(InvalidAudioFileIdException())
            }
        }
    }

    override fun getAudioFileFromIdFlow(id: Long, readMetaData: Boolean): Flow<ResourcedDetailedRecordingModel> {
        return callbackFlow {
            // send loading
            trySend(Resource.Loading)

            launch {
                val result = getAudioFileFromId(id, false)
                result.fold(
                    onSuccess = { model ->
                        // send the data without metadata
                        send(Resource.Success(model))
                        // evaluate metadata
                        val metaData = evaluateWithTimeRead(
                            loggingTag = TAG,
                            readTime = BuildConfig.DEBUG,
                        ) {
                            if (!readMetaData) return@evaluateWithTimeRead null
                            extractor.extractMediaData(model.fileUri)
                        }
                        val modelWithMetaData = model.copy(metaData = metaData)
                        // send data with metadata
                        send(Resource.Success(modelWithMetaData))
                    },
                    onFailure = { err ->
                        if (err is Exception) send(Resource.Error(err))
                    },
                )
            }

            val contentObserver = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) {
                    launch {
                        val updated = getAudioFileFromId(id, readMetaData)
                        updated.fold(
                            onSuccess = { send(Resource.Success(it)) },
                            onFailure = {
                                send(Resource.Error(Exception(it)))
                            },
                        )
                    }
                }
            }

            val fileContentUri =
                ContentUris.withAppendedId(RecordingsConstants.AUDIO_VOLUME_URI, id)
            Log.d(TAG, "ADDED CONTENT OBSERVER FOR $fileContentUri")
            contentResolver.registerContentObserver(fileContentUri, false, contentObserver)

            awaitClose {
                Log.d(TAG, "REMOVED CONTENT OBSERVER FOR $fileContentUri")
                contentResolver.unregisterContentObserver(contentObserver)
            }
        }.flowOn(ioDispatcher)
    }

    override suspend fun getAudioFileFromId(id: Long, readMetaData: Boolean): Result<AudioFileModel> {

        val selection = "${MediaStore.Audio.AudioColumns._ID} = ?"
        val selectionArgs = arrayOf("$id")

        val bundle = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
        }

        return withContext(ioDispatcher) {
            runCatching {
                contentResolver.query(
                    RecordingsConstants.AUDIO_VOLUME_URI,
                    _projection,
                    bundle,
                    null,
                )?.use { cur ->
                    val result = evaluateValuesFromCursor(cur)
                        ?: return@withContext Result.failure(InvalidAudioFileIdException())

                    val metaData = evaluateWithTimeRead(
                        loggingTag = TAG,
                        readTime = BuildConfig.DEBUG,
                    ) {
                        if (!readMetaData) return@use result
                        extractor.extractMediaData(result.fileUri)
                    }
                    result.copy(metaData = metaData)
                } ?: return@withContext Result.failure(InvalidAudioFileIdException())
            }
        }
    }


    override suspend fun getAudioFileFromUri(uri: String, readMetaData: Boolean): Result<AudioFileModel> {
        val contentUri = uri.toUri()

        return withContext(ioDispatcher) {
            try {
                val projection = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
                val (displayName, size) = contentResolver.query(contentUri, projection, null, null)
                    ?.use { cursor ->
                        if (!cursor.moveToFirst()) return@use null to 0L

                        val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                        val name = if (nameColumn >= 0) cursor.getStringOrNull(nameColumn) else null
                        val size = if (sizeColumn >= 0) cursor.getLongOrNull(sizeColumn) else null

                        name to (size ?: 0L)
                    } ?: (null to 0L)

                if (displayName == null) return@withContext Result.failure(InvalidAudioFileIdException())
                val mimeType = contentResolver.getType(contentUri) ?: AUDIO_MIME_TYPE

                val metaData = async {
                    evaluateWithTimeRead(
                        loggingTag = TAG,
                        readTime = BuildConfig.DEBUG,
                    ) {
                        if (!readMetaData) return@evaluateWithTimeRead null
                        extractor.extractMediaData(uri)
                    }
                }

                val durationDeferred = async { contentUri.readDuration() }
                val lastModifiedDeferred = async { contentUri.readLastModified() }

                val model = AudioFileModel(
                    id = -1L,
                    title = displayName.substringBeforeLast('.', displayName),
                    displayName = displayName,
                    size = size,
                    duration = durationDeferred.await(),
                    fileUri = uri,
                    mimeType = mimeType,
                    lastModified = lastModifiedDeferred.await(),
                    metaData = metaData.await(),
                )
                Result.success(model)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Result.failure(e)
            }
        }
    }

    private suspend fun Uri.readLastModified(): LocalDateTime {
        val lastModified = withContext(ioDispatcher) {
            try {
                val projection = arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                contentResolver.query(this@readLastModified, projection, null, null)
                    ?.use { cursor -> if (!cursor.moveToFirst()) null else cursor.getLongOrNull(0) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                null
            }
        }
        val timeZone = timeZoneContext.currentTimeZone()
        return lastModified?.milliseconds?.toLocalDateTime(timeZone)
            ?: Clock.System.now().toLocalDateTime(timeZone)
    }

    private suspend fun Uri.readDuration(): Duration {
        val retriever = MediaMetadataRetriever()
        return withContext(ioDispatcher) {
            try {
                retriever.setDataSource(context, this@readDuration)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?: 0L
                duration.milliseconds
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                Duration.ZERO
            } finally {
                retriever.release()
            }
        }
    }

    private suspend fun evaluateValuesFromCursor(cursor: Cursor): AudioFileModel? = withContext(ioDispatcher) {

        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns._ID)
        val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.TITLE)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.DISPLAY_NAME)
        val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.DURATION)
        val sizeColum = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.SIZE)
        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.DATE_MODIFIED)
        val pathColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.DATA)
        val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.AudioColumns.MIME_TYPE)

        if (!cursor.moveToFirst()) return@withContext null

        val id = cursor.getLong(idColumn)
        val title = cursor.getString(titleColumn)
        val displayName = cursor.getString(nameColumn)
        val duration = cursor.getLong(durationColumn)
        val size = cursor.getLong(sizeColum)
        val lastModified = cursor.getInt(dataCol)
        val relPath = cursor.getString(pathColumn)
        val mimeType = cursor.getString(mimeTypeColumn)
        val contentUri = ContentUris.withAppendedId(RecordingsConstants.AUDIO_VOLUME_URI, id)
        val timeZone = timeZoneContext.currentTimeZone()

        AudioFileModel(
            id = id,
            title = title,
            displayName = displayName,
            duration = duration.milliseconds,
            size = size,
            fileUri = contentUri.toString(),
            lastModified = lastModified.seconds.toLocalDateTime(timeZone),
            path = relPath,
            mimeType = mimeType,
        )
    }

    companion object {
        private const val TAG = "PLAYER_FILE_PROVIDER"
        private const val AUDIO_MIME_TYPE = "audio/*"
    }
}
