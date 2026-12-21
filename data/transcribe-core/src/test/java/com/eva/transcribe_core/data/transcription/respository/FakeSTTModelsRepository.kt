package com.eva.transcribe_core.data.transcription.respository

import com.eva.foundation.result.Resource
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeSTTModelsRepository(
    private val models: Map<String, STTModel>,
) : STTModelsRepository {

    override fun readAllSSTModels(): Flow<Resource<List<STTModel>, Exception>> = emptyFlow()

    override fun readLegacySTTModels(): Flow<Resource<List<STTModel>, Exception>> = emptyFlow()

    override suspend fun updateSTTModel(model: STTModel): Result<STTModel> =
        Result.success(model)

    override suspend fun deleteSTTModelFile(model: STTModel): Result<STTModel> =
        Result.success(model)

    override suspend fun readModelByLanguage(modelId: String): Result<STTModel> {
        val model = models[modelId] ?: return Result.failure(NoSuchElementException(modelId))
        return Result.success(model)
    }
}
