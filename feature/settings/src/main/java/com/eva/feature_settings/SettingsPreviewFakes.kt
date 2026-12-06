package com.eva.feature_settings

import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState

internal object SettingsPreviewFakes {

    val STT_MODELS_LIST = listOf(
        STTModel(
            modelId = "Custom model 01",
            name = "English",
            displayName = "English",
        ),
        STTModel(
            modelId = "Custom model 02",
            name = "Hindi",
            displayName = "Hindi",

            ),
        STTModel(
            modelId = "Custom model 03",
            name = "bn",
            displayName = "Bangla",
        ),
    ).map { SpeechToTextUIModel(it) }

    val STT_MODEL = SpeechToTextUIModel(
        STTModel(
            modelId = "Custom model 01",
            name = "English",
            displayName = "English",
        ),
    )

    val STT_ADDONS_LIST = listOf(
        STTModel(
            modelId = "punctuations",
            name = "punct",
            displayName = "Punctuation (English)",
            engine = "punctuation",
            state = STTModelState.UN_AVAILABLE,
            archiveSize = 30_667_839,
        ),
    ).map { SpeechToTextUIModel(it) }

    val SPEECH_ENHANCER_MODEL_INFO = SpeechEnhancerModelMetadata(
        id = "deepfilternet3",
        displayName = "DeepFilterNet 3",
        version = "1",
        totalSizeBytes = 8_591_514L,
    )
}
