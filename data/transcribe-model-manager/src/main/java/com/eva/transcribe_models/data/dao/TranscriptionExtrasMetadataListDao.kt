package com.eva.transcribe_models.data.dao

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TranscriptionExtrasMetadataListDao(
    @SerialName("models") val models: List<TranscriptionExtrasMetadataDao> = emptyList(),
)
