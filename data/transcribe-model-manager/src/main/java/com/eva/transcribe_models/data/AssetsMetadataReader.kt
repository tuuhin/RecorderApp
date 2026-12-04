package com.eva.transcribe_models.data

import android.content.Context
import android.util.Log
import com.eva.transcribe_models.data.dao.ModelsMetadataListDao
import com.eva.transcribe_models.data.dao.TranscriptionExtrasMetadataListDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream

@OptIn(ExperimentalSerializationApi::class)
internal class AssetsMetadataReader(
    private val context: Context,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun readTranscriptionExtras(): Result<TranscriptionExtrasMetadataListDao> {
        return withContext(ioDispatcher) {
            try {
                val result = context.assets.open(TRANSCRIPTION_EXTRAS_METADATA_FILE)
                    .use { stream -> json.decodeFromStream<TranscriptionExtrasMetadataListDao>(stream) }
                Result.success(result)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "UTILS METADATA FILE CANNOT BE READ", e)
                Result.failure(e)
            }
        }
    }

    suspend fun readModelsCatalogue(): Result<ModelsMetadataListDao> {
        return withContext(ioDispatcher) {
            try {
                val result = context.assets.open(MODELS_METADATA_FILE)
                    .use { stream -> json.decodeFromStream<ModelsMetadataListDao>(stream) }
                Result.success(result)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "METADATA FILE CANNOT BE READ", e)
                Result.failure(e)
            }
        }
    }

    companion object {
        private const val TAG = "ASSETS_METADATA_READER"
        private const val MODELS_METADATA_FILE = "stt_models_metadata.json"
        private const val TRANSCRIPTION_EXTRAS_METADATA_FILE = "transcription_utils_metadata.json"
    }
}
