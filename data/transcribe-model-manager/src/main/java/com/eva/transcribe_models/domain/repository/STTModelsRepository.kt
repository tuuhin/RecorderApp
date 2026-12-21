package com.eva.transcribe_models.domain.repository

import com.eva.foundation.result.Resource
import com.eva.transcribe_models.domain.models.STTModel
import kotlinx.coroutines.flow.Flow

interface STTModelsRepository {

    /**
     * Observes the models that the app currently supports.
     *
     * Legacy and deprecated entries (for example Vosk models installed by older
     * versions of the app) are excluded on purpose. They are exposed through
     * [readLegacySTTModels] so the user can review and free the storage they
     * occupy. Collecting this flow also syncs the bundled asset catalogue into
     * the database.
     */
	fun readAllSSTModels(): Flow<Resource<List<STTModel>, Exception>>

    /**
     * Observes the models that are no longer used by the app.
     *
     * These entries are kept only so the user can delete the storage they take.
     * They are never offered for selection or download.
     */
    fun readLegacySTTModels(): Flow<Resource<List<STTModel>, Exception>>

    /**
     * Inserts or updates the given model and returns the persisted copy.
     */
	suspend fun updateSTTModel(model: STTModel): Result<STTModel>

    /**
     * Deletes the downloaded files of the given model and marks it as unavailable.
     */
	suspend fun deleteSTTModelFile(model: STTModel): Result<STTModel>

    /**
     * Reads a single model by its id, failing when no entry exists.
     */
	suspend fun readModelByLanguage(modelId: String): Result<STTModel>
}
