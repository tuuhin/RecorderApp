package com.eva.transcribe_models.data.dao

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ModelsMetadataListDao(
    @SerialName("models")
    val models: List<ModelMetadataDao> = emptyList(),
)
