package com.eva.transcribe_models.data.dao

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ModelMetadataDao(
    @SerialName("id") val modelId: String,
    @SerialName("name") val name: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("locale") val locale: String = "en-US",
    @SerialName("version") val version: String,
    @SerialName("engine") val engine: String = "zipformer",
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("license") val license: String,
    @SerialName("license_url") val licenseUrl: String? = null,
    @SerialName("source_uri") val sourceUri: String? = null,
    @SerialName("base_uri") val baseUri: String,
    @SerialName("files") val files: List<ModelFileMetadataDao> = emptyList(),
)
