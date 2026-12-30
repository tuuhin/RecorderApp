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
            locale = "en-US",
            downloadedVersion = "2023-06-26",
            archiveSize = 72_654_782,
            checksum = "9f5e5a72c7d2829635bd074fce92b6bbd5b78da8a52e7ad8ed1be933f366b99d",
            license = "Apache-2.0",
            licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
            state = STTModelState.DOWNLOADED,
        ),
        STTModel(
            modelId = "Custom model 02",
            name = "Hindi",
            displayName = "Hindi",
            locale = "hi-IN",
            downloadedVersion = "2023-06-26",
            archiveSize = 128_227_451,
            checksum = "d944208d660d67c8d72cd2acaeac971fa5ceb8c80e76c1968148846fedd6e297",
            license = "Apache-2.0",
            licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
            state = STTModelState.DOWNLOADING,
        ),
        STTModel(
            modelId = "Custom model 03",
            name = "bn",
            displayName = "Bangla",
            locale = "bn-IN",
            downloadedVersion = "2023-06-26",
            archiveSize = 41_562_325,
            checksum = "563fde436d16cf7607cf408cd6b30909819d03162652ef389c2450ced3f45ac1",
            license = "Apache-2.0",
            licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        ),
    ).map { model ->
        if (model.state == STTModelState.DOWNLOADING) {
            SpeechToTextUIModel(
                model = model,
                progress = { 0.42f },
                isRunning = true,
            )
        } else {
            SpeechToTextUIModel(model)
        }
    }

    val STT_MODEL = STT_MODELS_LIST.first()

    val STT_MODEL_DOWNLOADING = STT_MODELS_LIST[1]

    val STT_MODEL_DOWNLOADED = STT_MODELS_LIST[2].copy(
        model = STT_MODELS_LIST[2].model.copy(state = STTModelState.DOWNLOADED),
    )

    val STT_ADDONS_LIST = listOf(
        STTModel(
            modelId = "punctuations",
            name = "punct",
            displayName = "Punctuation (English)",
            engine = "punctuation",
            state = STTModelState.UN_AVAILABLE,
            archiveSize = 30_667_839,
            checksum = "9f5e5a72c7d2829635bd074fce92b6bbd5b78da8a52e7ad8ed1be933f366b99d",
            downloadedVersion = "2024-08-06",
            license = "Apache-2.0",
            licenseUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/tag/punctuation-models",
        ),
    ).map { SpeechToTextUIModel(it) }

    val STT_LEGACY_MODELS_LIST = listOf(
        STTModel(
            modelId = "vosk-en-small",
            name = "vosk-model-small-en-us",
            displayName = "English (Vosk)",
            locale = "en-US",
            engine = "vosk",
            archiveSize = 41_562_325,
            state = STTModelState.DOWNLOADED,
        ),
        STTModel(
            modelId = "vosk-hi-small",
            name = "vosk-model-small-hi",
            displayName = "Hindi (Vosk)",
            locale = "hi-IN",
            engine = "vosk",
            archiveSize = 47_464_284,
            state = STTModelState.DOWNLOADED,
        ),
    ).map { SpeechToTextUIModel(it) }

    val SPEECH_ENHANCER_MODEL_INFO = SpeechEnhancerModelMetadata(
        id = "deepfilternet3",
        displayName = "DeepFilterNet 3",
        version = "1",
        totalSizeBytes = 8_591_514L,
    )
}
