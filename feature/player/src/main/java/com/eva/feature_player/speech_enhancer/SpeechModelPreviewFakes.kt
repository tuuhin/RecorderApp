package com.eva.feature_player.speech_enhancer

import com.eva.speech_enhancements.model_manager.data.SpeechEnhancerModelMetadata

internal object SpeechModelPreviewFakes {

    val PREVIEW_MODEL_INFO = SpeechEnhancerModelMetadata(
        id = "deepfilternet3",
        displayName = "DeepFilterNet 3",
        version = "1",
        totalSizeBytes = 8_591_514L,
    )
}
