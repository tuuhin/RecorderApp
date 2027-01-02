package com.eva.feature_settings.utils

import com.eva.billing.domain.models.ProStatus
import com.eva.datastore.domain.models.RecorderAudioSettings
import com.eva.datastore.domain.models.RecorderFileSettings
import com.eva.recordings.domain.models.DeviceTotalStorageModel

internal data class AudioSettingsUiState(
    val audioSettings: RecorderAudioSettings = RecorderAudioSettings(),
    val fileSettings: RecorderFileSettings = RecorderFileSettings(),
    val storageModel: DeviceTotalStorageModel = DeviceTotalStorageModel(),
    val isBillingAvailable: Boolean = false,
    val proStatus: ProStatus = ProStatus.UNLOCKED,
)
