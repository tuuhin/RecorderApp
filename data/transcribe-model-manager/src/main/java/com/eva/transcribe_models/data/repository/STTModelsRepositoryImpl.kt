package com.eva.transcribe_models.data.repository

import android.util.Log
import androidx.core.net.toFile
import androidx.core.net.toUri
import com.eva.database.dao.STTModelsDao
import com.eva.database.entity.STTModelEntity
import com.eva.foundation.result.Resource
import com.eva.transcribe_models.data.AssetsMetadataReader
import com.eva.transcribe_models.data.mappers.encodeFilesManifest
import com.eva.transcribe_models.data.mappers.toEntity
import com.eva.transcribe_models.data.mappers.toModel
import com.eva.transcribe_models.domain.exceptions.STTModelEntryUpdateFailedException
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_models.domain.repository.STTModelsRepository
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import okio.IOException


internal class STTModelsRepositoryImpl(
    private val dao: STTModelsDao,
    private val assetsMetadataReader: AssetsMetadataReader,
    private val timeZoneContext: TimeZoneContext,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : STTModelsRepository {

    override fun readAllSSTModels(): Flow<Resource<List<STTModel>, Exception>> =
        readModels(syncCatalogue = true) { entity -> entity.engine.lowercase() !in LEGACY_ENGINES }

    override fun readLegacySTTModels(): Flow<Resource<List<STTModel>, Exception>> =
        readModels(syncCatalogue = false) { entity -> entity.engine.lowercase() in LEGACY_ENGINES }

    private fun readModels(
        syncCatalogue: Boolean,
        filter: (STTModelEntity) -> Boolean,
    ): Flow<Resource<List<STTModel>, Exception>> {
        return channelFlow {
            // a separate launch to set the tone
            if (syncCatalogue) launch { syncAssetsToManifest() }

            // now do the read
            dao.readModelsAsFlow()
                .onStart { trySend(Resource.Loading) }
                .catch { err ->
                    if (err is CancellationException) {
                        Log.d(TAG, "FLOW IS CANCELLED")
                    } else if (err is Exception) trySend(Resource.Error(err))
                }
                .collectLatest { entities ->
                    val models = entities.filter(filter).map { it.toModel() }
                    send(Resource.Success(models))
                }
        }.flowOn(ioDispatcher)
    }

    override suspend fun updateSTTModel(model: STTModel): Result<STTModel> {
        return try {
            dao.updateOrInsertEntity(model.toEntity(timeZoneContext.currentTimeZone()))
            val readModel = dao.readModelById(model.modelId)
                ?: return Result.failure(STTModelEntryUpdateFailedException())
            Result.success(readModel.toModel())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "SOME ERROR WHILE UPDATE", e)
            Result.failure(e)
        }
    }

    override suspend fun deleteSTTModelFile(model: STTModel): Result<STTModel> {
        return try {
            val path = model.localModelURI
                ?: return Result.failure(Exception("Model is not downloaded"))

            withContext(ioDispatcher) {
                Log.d(TAG, "DELETING THE MODEL FOLDER :${model.modelId}")
                val file = path.toUri().toFile()
                val isDeleted = file.deleteRecursively()
                if (!isDeleted) throw IOException("Failed to delete the file")
            }

            val updatedModel =
                model.copy(localModelURI = null, state = STTModelState.UN_AVAILABLE)
                    .toEntity(timeZoneContext.currentTimeZone())

            dao.updateOrInsertEntity(updatedModel)
            val readModel = dao.readModelById(model.modelId)
                ?: return Result.failure(STTModelEntryUpdateFailedException())
            Result.success(readModel.toModel())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "SOME ERROR WHILE DELETE", e)
            Result.failure(e)
        }
    }


    override suspend fun readModelByLanguage(modelId: String): Result<STTModel> {
        return try {
            val readModel = dao.readModelById(modelId)
                ?: return Result.failure(STTModelEntryUpdateFailedException())
            Result.success(readModel.toModel())
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "SOME ERROR WHILE UPDATE", e)
            Result.failure(e)
        }
    }

    suspend fun syncAssetsToManifest(): Result<Boolean> {
        val timeZone = timeZoneContext.currentTimeZone()
        val metadataResult = assetsMetadataReader.readModelsCatalogue()

        if (metadataResult.isFailure) {
            return Result.failure(
                metadataResult.exceptionOrNull() ?: Exception("Unknown metadata exception"),
            )
        }

        val extrasResult = assetsMetadataReader.readTranscriptionExtras()

        if (extrasResult.isFailure) {
            return Result.failure(
                extrasResult.exceptionOrNull() ?: Exception("Unknown utils metadata exception"),
            )
        }

        return try {
            val assetsModels = metadataResult.getOrThrow().models
            val assetUtils = extrasResult.getOrThrow().models
            val dbModels = dao.readAllModelData()

            pruneCatalogOrphans(
                catalogIds = assetsModels.map { it.modelId } + assetUtils.map { it.utilId },
                dbModels = dbModels,
            )

            val dbModelsById = dbModels.associateBy { it.modelId }
            val now = Clock.System.now().toLocalDateTime(timeZone)

            val modelActions = assetsModels.mapNotNull { metadata ->
                val existing = dbModelsById[metadata.modelId]

                if (existing == null) {
                    // New model: create with default local installation state.
                    metadata.toEntity(timeZone)
                } else {
                    val versionChanged =
                        existing.externalModelVersion != metadata.version

                    val updatedEntity = existing.copy(
                        name = metadata.name,
                        displayName = metadata.displayName,
                        locale = metadata.locale,
                        engine = metadata.engine,
                        externalModelURI = metadata.baseUri,
                        externalModelVersion = metadata.version,
                        archiveSize = metadata.sizeBytes,
                        archiveFormat = "files",
                        checksum = null,
                        license = metadata.license,
                        filesManifest = encodeFilesManifest(metadata.files),
                        licenseUrl = metadata.licenseUrl,

                        status = when {
                            versionChanged &&
                                existing.status == STTModelEntity.ModelStatus.DOWNLOADED ->
                                STTModelEntity.ModelStatus.UPDATE_AVAILABLE

                            else -> existing.status
                        },
                    )

                    // Avoid unnecessary database updates.
                    if (updatedEntity != existing) {
                        updatedEntity.copy(updatedAt = now)
                    } else {
                        null
                    }
                }
            }

            val utilActions = assetUtils.mapNotNull { metadata ->
                val existing = dbModelsById[metadata.utilId]

                if (existing == null) {
                    metadata.toEntity(timeZone)
                } else {
                    val versionChanged =
                        existing.externalModelVersion != metadata.version

                    val updatedEntity = existing.copy(
                        name = metadata.name,
                        displayName = metadata.displayName,
                        engine = metadata.type,
                        externalModelURI = metadata.baseUri,
                        externalModelVersion = metadata.version,
                        archiveSize = metadata.sizeBytes,
                        archiveFormat = metadata.archive?.format ?: "files",
                        checksum = metadata.archive?.checksum,
                        license = metadata.license,
                        filesManifest = encodeFilesManifest(metadata.files, metadata.archive),
                        licenseUrl = metadata.licenseUrl,

                        status = when {
                            versionChanged &&
                                existing.status == STTModelEntity.ModelStatus.DOWNLOADED ->
                                STTModelEntity.ModelStatus.UPDATE_AVAILABLE

                            else -> existing.status
                        },
                    )

                    if (updatedEntity != existing) {
                        updatedEntity.copy(updatedAt = now)
                    } else {
                        null
                    }
                }
            }

            val actions = modelActions + utilActions

            if (actions.isEmpty()) {
                Log.d(TAG, "MODEL CATALOGUE IS ALREADY UP TO DATE")
                Result.success(false)
            } else {
                Log.d(TAG, "SYNCING ${actions.size} MODEL ENTRIES")

                dao.updateOrInsertModelEntities(actions)

                Result.success(true)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e

            Log.e(TAG, "FAILED TO SYNC MODEL CATALOGUE", e)
            Result.failure(e)
        }
    }

    private suspend fun pruneCatalogOrphans(
        catalogIds: List<String>,
        dbModels: List<STTModelEntity>,
    ) {
        val knownIds = catalogIds.toMutableSet()

        val orphanedModels = dbModels.filter { model ->
            model.status == STTModelEntity.ModelStatus.NOT_READY && model.modelId !in knownIds
        }

        if (orphanedModels.isEmpty()) return

        Log.d(TAG, "PRUNING ${orphanedModels.size} ORPHANED MODEL ENTRIES")
        orphanedModels.forEach { dao.deleteModelEntity(it) }
    }

    companion object {
        private const val TAG = "STT_MODELS_REPOSITORY"
        private val LEGACY_ENGINES = setOf("vosk")
    }
}
