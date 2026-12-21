package com.eva.recordings.data.provider

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.database.SQLException
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import androidx.core.net.toUri
import com.eva.datastore.domain.repository.RecorderFileSettingsRepo
import com.eva.foundation.result.Resource
import com.eva.recordings.R
import com.eva.recordings.data.wrapper.RecordingsConstants
import com.eva.recordings.data.wrapper.RecordingsContentResolverWrapper
import com.eva.recordings.domain.exceptions.InvalidRecordingIdException
import com.eva.recordings.domain.exceptions.NoRecordingsModifiedOrDeletedException
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.recordings.domain.provider.ResourcedVoiceRecordingModels
import com.eva.recordings.domain.provider.VoiceRecordingModels
import com.eva.recordings.domain.provider.VoiceRecordingsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext

private const val LOGGER_TAG = "VOICE_RECORDINGS_PROVIDER"

internal class VoiceRecordingsProviderImpl(
    private val context: Context,
    private val fileSettingsRepo: RecorderFileSettingsRepo,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    timeZoneContext: TimeZoneContext,
) : RecordingsContentResolverWrapper(context, ioDispatcher, timeZoneContext), VoiceRecordingsProvider {

    private fun recordingFlowWithExternalReadEnabled(allowExternalRead: Boolean)
        : Flow<VoiceRecordingModels> {
        return callbackFlow {

            launch(ioDispatcher) {
                val recordings = getVoiceRecordings(allowExternalRead)
                send(recordings)
            }

            val observer = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) {
                    super.onChange(selfChange)
                    // observer has found some changes launch a new coroutine to update data
                    launch(ioDispatcher) {
                        val recordings = getVoiceRecordings(allowExternalRead)
                        send(recordings)
                    }
                }
            }

            Log.d(LOGGER_TAG, "ADDED OBSERVER FOR VOICE RECORDINGS")
            contentResolver.registerContentObserver(
                RecordingsConstants.AUDIO_VOLUME_URI,
                true,
                observer,
            )

            awaitClose {
                // the launch will get automatically canceled when closed
                Log.d(LOGGER_TAG, "CANCEL OBSERVER FOR RECORDINGS")
                contentResolver.unregisterContentObserver(observer)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val voiceRecordingsFlow: Flow<VoiceRecordingModels>
        get() = fileSettingsRepo.fileSettingsFlow
            .map { settings -> settings.allowExternalRead }
            .distinctUntilChanged()
            .flatMapLatest(::recordingFlowWithExternalReadEnabled)
            .catch { err -> err.printStackTrace() }


    override val voiceRecordingsOnlyThisApp: Flow<ResourcedVoiceRecordingModels>
        get() = flow {
            try {
                // emit loading
                emit(Resource.Loading)
                // emit the models
                val recordings = recordingFlowWithExternalReadEnabled(false).map {
                    Resource.Success<VoiceRecordingModels, Exception>(data = it)
                }
                // emit the recordings with the correct owner name
                emitAll(recordings)
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error(e))
            }
        }

    override suspend fun getVoiceRecordings(queryOthers: Boolean): VoiceRecordingModels {
        val queryBundle = Bundle()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && queryOthers) {
            // they are of owner package and external recordings
            val selection = buildString {
                append(MediaStore.Audio.AudioColumns.IS_RECORDING)
                append(" = ? ")
            }
            val selectionArgs = arrayOf("1")
            queryBundle.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
            queryBundle.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
        } else {
            // only owner package
            val selection = buildString {
                append(MediaStore.Audio.AudioColumns.OWNER_PACKAGE_NAME)
                append(" = ? ")
            }
            val selectionArgs = arrayOf(context.packageName)
            // items only of this package
            queryBundle.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
            queryBundle.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
        }

        val sortColumns = arrayOf(MediaStore.Audio.AudioColumns.DATE_ADDED)
        val otherExtras = Bundle().apply {
            putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, sortColumns)
            putInt(
                ContentResolver.QUERY_ARG_SORT_DIRECTION,
                ContentResolver.QUERY_SORT_DIRECTION_DESCENDING,
            )
        }

        val selectionBundle = queryBundle.apply { putAll(otherExtras) }

        return withContext(ioDispatcher) {
            contentResolver.query(
                RecordingsConstants.AUDIO_VOLUME_URI,
                recordingsProjection,
                selectionBundle,
                null,
            )
                ?.use { cursor -> readNormalRecordingsFromCursor(cursor) }
                ?: emptyList()
        }
    }


    override suspend fun getVoiceRecordingAsResourceFromId(recordingId: Long): Resource<RecordedVoiceModel, Exception> {
        val recordingUri =
            ContentUris.withAppendedId(RecordingsConstants.AUDIO_VOLUME_URI, recordingId)
        return try {
            val models = withContext(ioDispatcher) {
                contentResolver.query(recordingUri, recordingsProjection, null, null)
                    ?.use(::readNormalRecordingsFromCursor)
                    ?: emptyList()
            }
            models.firstOrNull()?.let { result -> Resource.Success(data = result) }
                ?: Resource.Error(InvalidRecordingIdException())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Resource.Error(e)
        }
    }


    override suspend fun deleteFileFromUri(uri: String): Resource<Unit, Exception> {
        return withContext(ioDispatcher) {
            try {
                val deleteRow = contentResolver.delete(uri.toUri(), null, null)
                if (deleteRow == 0)
                    return@withContext Resource.Error(NoRecordingsModifiedOrDeletedException())

                Resource.Success(
                    data = Unit,
                    message = context.getString(R.string.rename_recording_success),
                )
            } catch (e: SecurityException) {
                Resource.Error(e, "SECURITY EXCEPTION")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                Resource.Error(e)
            }
        }
    }

    override suspend fun deleteFileFromId(id: Long): Resource<Unit, Exception> {
        val selection = "${MediaStore.Audio.AudioColumns._ID} = ? "
        val selectionArgs = arrayOf("$id")

        val bundle = Bundle().apply {
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
        }

        return withContext(ioDispatcher) {
            try {
                val deleteRow = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                    contentResolver.delete(RecordingsConstants.AUDIO_VOLUME_URI, bundle)
                else contentResolver.delete(
                    RecordingsConstants.AUDIO_VOLUME_URI,
                    selection,
                    selectionArgs,
                )

                return@withContext if (deleteRow == 1)
                    Resource.Success(
                        data = Unit,
                        message = context.getString(R.string.rename_recording_success),
                    )
                else Resource.Error(NoRecordingsModifiedOrDeletedException())

            } catch (e: SecurityException) {
                Resource.Error(e, "Cannot delete file don't have access")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                Resource.Error(e)
            }
        }
    }

    override suspend fun permanentlyDeleteRecordedVoices(recordings: Collection<RecordedVoiceModel>)
        : Resource<Unit, Exception> {

        val filesFromThisApp = recordings.filter { it.owner == context.packageName }

        return withContext(ioDispatcher) {
            try {
                val urisToDelete = filesFromThisApp.map { model -> model.fileUri.toUri() }.toSet()
                permanentlyDeleteURIFromScopedStorage(urisToDelete)
                Resource.Success(
                    data = Unit,
                    message = context.getString(R.string.recording_delete_request_success),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                val errorMessage = context.getString(R.string.recording_delete_request_failed)
                Resource.Error(e, errorMessage)
            }
        }
    }

    override fun renameRecording(
        recording: RecordedVoiceModel,
        newName: String,
    ): Flow<Resource<Unit, Exception>> {
        return flow {
            try {
                emit(Resource.Loading)
                val uri = recording.fileUri.toUri()
                val contentValues = ContentValues().apply {
                    put(MediaStore.Audio.AudioColumns.DISPLAY_NAME, newName)
                }
                val isSuccess = withContext(ioDispatcher) {
                    contentResolver.update(uri, contentValues, null, null)
                } == 1

                val res: Resource<Unit, Exception> = if (isSuccess)
                    Resource.Success(
                        data = Unit,
                        message = context.getString(R.string.rename_recording_success),
                    )
                else Resource.Error(NoRecordingsModifiedOrDeletedException())

                emit(res)

            } catch (e: SecurityException) {
                Log.e(LOGGER_TAG, "DON'T HAVE OWNER ACCESS", e)
                emit(Resource.Error(e, message = context.getString(R.string.metadata_modify_permission_denied)))
            } catch (e: SQLException) {
                emit(Resource.Error(e, "SQL EXCEPTION"))
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error(e))
            }
        }
    }
}
