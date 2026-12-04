package com.eva.transcribe_models.data.dao

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ModelArchiveMetadataDao(
    @SerialName("name") val name: String,
    @SerialName("format") val format: String,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("checksum_sha256") val checksum: String,
)
