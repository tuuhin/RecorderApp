package com.eva.transcribe_models.data.mappers

import com.eva.database.entity.STTModelEntity
import com.eva.transcribe_models.data.dao.ModelArchiveMetadataDao
import com.eva.transcribe_models.data.dao.ModelFileMetadataDao
import com.eva.transcribe_models.data.dao.ModelMetadataDao
import com.eva.transcribe_models.data.dao.TranscriptionExtrasMetadataDao
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelArchive
import com.eva.transcribe_models.domain.models.STTModelFile
import com.eva.transcribe_models.domain.models.STTModelState
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val manifestJson = Json { ignoreUnknownKeys = true }

@Serializable
internal data class STTModelFilesManifest(
    @SerialName("files") val files: List<ModelFileMetadataDao> = emptyList(),
    @SerialName("archive") val archive: ModelArchiveMetadataDao? = null,
)

internal fun encodeFilesManifest(
    files: List<ModelFileMetadataDao>,
    archive: ModelArchiveMetadataDao? = null,
): String? {
    if (files.isEmpty()) return null
    return manifestJson.encodeToString(
        STTModelFilesManifest.serializer(),
        STTModelFilesManifest(files = files, archive = archive),
    )
}

internal fun STTModel.toEntity(
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): STTModelEntity = STTModelEntity(
    modelId = modelId,
    name = name,
    displayName = displayName,
    locale = locale,
    engine = engine,
    externalModelURI = downloadURI,
    externalModelVersion = downloadedVersion,
    archiveSize = archiveSize,
    archiveFormat = archiveFormat,
    checksum = checksum,
    license = license ?: "",
    filesManifest = files?.let { modelFiles ->
        encodeFilesManifest(modelFiles.map { it.toMetadata() }, archive?.toMetadata())
    },
    licenseUrl = licenseUrl,
    modelURI = localModelURI,
    status = when (state) {
        STTModelState.UN_AVAILABLE -> STTModelEntity.ModelStatus.NOT_READY
        STTModelState.DOWNLOADING -> STTModelEntity.ModelStatus.DOWNLOADING
        STTModelState.DOWNLOADED -> STTModelEntity.ModelStatus.DOWNLOADED
        STTModelState.UPDATE_AVAILABLE -> STTModelEntity.ModelStatus.UPDATE_AVAILABLE
    },
    updatedAt = Clock.System.now().toLocalDateTime(timeZone),
)

internal fun STTModelEntity.toModel(): STTModel {
    val manifest = filesManifest?.let { rawManifest ->
        runCatching {
            manifestJson.decodeFromString(STTModelFilesManifest.serializer(), rawManifest)
        }.getOrNull()
    }

    return STTModel(
        modelId = modelId,
        name = name,
        displayName = displayName,
        locale = locale,
        engine = engine,
        downloadURI = externalModelURI,
        downloadedVersion = externalModelVersion,
        archiveSize = archiveSize,
        archiveFormat = archiveFormat,
        checksum = checksum,
        license = license,
        licenseUrl = licenseUrl,
        files = manifest?.files?.map { it.toModel() },
        archive = manifest?.archive?.toModel(),
        localModelURI = modelURI,
        state = when (status) {
            STTModelEntity.ModelStatus.NOT_READY -> STTModelState.UN_AVAILABLE
            STTModelEntity.ModelStatus.DOWNLOADING -> STTModelState.DOWNLOADING
            STTModelEntity.ModelStatus.DOWNLOADED -> STTModelState.DOWNLOADED
            STTModelEntity.ModelStatus.UPDATE_AVAILABLE -> STTModelState.UPDATE_AVAILABLE
        },
    )
}

internal fun ModelMetadataDao.toEntity(
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): STTModelEntity = STTModelEntity(
    modelId = modelId,
    name = name,
    displayName = displayName,
    locale = locale,
    engine = engine,
    externalModelURI = baseUri,
    externalModelVersion = version,
    archiveSize = sizeBytes,
    archiveFormat = "files",
    checksum = null,
    license = license,
    filesManifest = encodeFilesManifest(files),
    licenseUrl = licenseUrl,
    updatedAt = Clock.System.now().toLocalDateTime(timeZone),
)

internal fun TranscriptionExtrasMetadataDao.toEntity(
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): STTModelEntity = STTModelEntity(
    modelId = utilId,
    name = name,
    displayName = displayName,
    locale = "",
    engine = type,
    externalModelURI = baseUri,
    externalModelVersion = version,
    archiveSize = sizeBytes,
    archiveFormat = archive?.format ?: "files",
    checksum = archive?.checksum,
    license = license,
    filesManifest = encodeFilesManifest(files, archive),
    licenseUrl = licenseUrl,
    updatedAt = Clock.System.now().toLocalDateTime(timeZone),
)

private fun STTModelFile.toMetadata(): ModelFileMetadataDao =
    ModelFileMetadataDao(name = name, sizeBytes = sizeBytes, checksum = checksum)

private fun ModelFileMetadataDao.toModel(): STTModelFile =
    STTModelFile(name = name, sizeBytes = sizeBytes, checksum = checksum)

private fun STTModelArchive.toMetadata(): ModelArchiveMetadataDao =
    ModelArchiveMetadataDao(
        name = name,
        format = format,
        sizeBytes = sizeBytes,
        checksum = checksum,
    )

private fun ModelArchiveMetadataDao.toModel(): STTModelArchive =
    STTModelArchive(name = name, format = format, sizeBytes = sizeBytes, checksum = checksum)
