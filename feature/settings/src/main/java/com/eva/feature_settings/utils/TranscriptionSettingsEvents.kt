package com.eva.feature_settings.utils

import com.eva.transcribe_models.domain.models.STTModel
import kotlin.uuid.Uuid

sealed interface TranscriptionSettingsEvents {
    data object OnToggleTranscriptions : TranscriptionSettingsEvents
    data object OnRemoveAllLegacyModels : TranscriptionSettingsEvents
    data class OnStartModelDownload(val model: STTModel) : TranscriptionSettingsEvents
    data class OnCancelModelDownload(val downloadId: Uuid) : TranscriptionSettingsEvents
    data class OnDeleteDownloadedModel(val model: STTModel) : TranscriptionSettingsEvents
    data class OnSelectModel(val model: STTModel? = null) : TranscriptionSettingsEvents
    data class OnDownloadAddon(val model: STTModel) : TranscriptionSettingsEvents
    data class OnDeleteAddon(val model: STTModel) : TranscriptionSettingsEvents
}
