package com.eva.feature_settings.screen

import androidx.lifecycle.viewModelScope
import com.eva.analytics.base.AnalyticsEvent
import com.eva.analytics.base.AnalyticsProperty
import com.eva.analytics.base.domain.AnalyticsManager
import com.eva.billing.domain.BillingManager
import com.eva.datastore.domain.repository.RecorderAudioSettingsRepo
import com.eva.datastore.domain.repository.RecorderFileSettingsRepo
import com.eva.designsystem.viewmodel.AppViewModel
import com.eva.designsystem.viewmodel.UIEvents
import com.eva.feature_settings.utils.AudioSettingsEvent
import com.eva.feature_settings.utils.AudioSettingsUiState
import com.eva.recordings.domain.models.DeviceTotalStorageModel
import com.eva.recordings.domain.provider.StorageInfoProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class AudioSettingsViewModel @Inject constructor(
    private val audioRepo: RecorderAudioSettingsRepo,
    private val fileRepo: RecorderFileSettingsRepo,
    private val storageInfo: StorageInfoProvider,
    private val analyticsManager: AnalyticsManager,
    private val billingManager: BillingManager,
) : AppViewModel() {

    init {
        analyticsManager.track(AnalyticsEvent.SettingsOpened)
    }

    private val _storageData = MutableStateFlow(DeviceTotalStorageModel())

    val uiState = combine(
        audioRepo.audioSettingsFlow,
        fileRepo.fileSettingsFlow,
        _storageData,
        billingManager.proStatus,
    ) { audioSettings, fileSettings, storageModel, proStatus ->
        AudioSettingsUiState(
            audioSettings = audioSettings,
            fileSettings = fileSettings,
            storageModel = storageModel,
            isBillingAvailable = billingManager.isBillingAvailable,
            proStatus = proStatus,
        )
    }.onStart { loadStorageData() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AudioSettingsUiState(),
        )

    override val uiEvent: SharedFlow<UIEvents>
        field = MutableSharedFlow<UIEvents>()


    fun onEvent(event: AudioSettingsEvent) = viewModelScope.launch {
        when (event) {
            is AudioSettingsEvent.OnEncoderChange -> {
                audioRepo.onEncoderChange(event.encoder)
                val encoder = event.encoder.name.lowercase()
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingCodecSelected,
                    properties = mapOf(AnalyticsProperty.Value to encoder),
                )
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "encoder",
                        AnalyticsProperty.Value to encoder,
                    ),
                )
            }

            is AudioSettingsEvent.OnQualityChange -> {
                audioRepo.onQualityChange(event.quality)
                val quality = event.quality.name.lowercase()
                analyticsManager.track(
                    event = AnalyticsEvent.RecordingQualitySelected,
                    properties = mapOf(AnalyticsProperty.Value to quality),
                )
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "quality",
                        AnalyticsProperty.Value to quality,
                    ),
                )
            }

            is AudioSettingsEvent.OnSkipSilencesChange -> {
                audioRepo.onSkipSilencesChange(event.skipAllowed)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "skip_silences",
                        AnalyticsProperty.Enabled to event.skipAllowed,
                    ),
                )
            }

            is AudioSettingsEvent.OnStereoModeChange -> {
                audioRepo.onStereoModeChange(event.mode)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "stereo_mode",
                        AnalyticsProperty.Enabled to event.mode,
                    ),
                )
            }

            is AudioSettingsEvent.OnPauseRecorderOnCalls -> {
                audioRepo.onPauseRecorderOnCallEnabled(event.isAllowed)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "pause_on_call",
                        AnalyticsProperty.Enabled to event.isAllowed,
                    ),
                )
            }

            is AudioSettingsEvent.OnUseBluetoothMicChanged -> {
                audioRepo.onUseBluetoothMicEnabled(event.isAllowed)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "bluetooth_mic",
                        AnalyticsProperty.Enabled to event.isAllowed,
                    ),
                )
            }

            is AudioSettingsEvent.OnAddLocationEnabled -> {
                audioRepo.onAddLocationEnabled(event.isEnabled)
                analyticsManager.track(
                    event = if (event.isEnabled) AnalyticsEvent.LocationTaggingEnabled
                    else AnalyticsEvent.LocationTaggingDisabled,
                )
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "location_tagging",
                        AnalyticsProperty.Enabled to event.isEnabled,
                    ),
                )
            }

            is AudioSettingsEvent.OnFormatChange -> {
                fileRepo.onFileNameFormatChange(event.format)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "file_name_format",
                        AnalyticsProperty.Value to event.format.name.lowercase(),
                    ),
                )
            }

            is AudioSettingsEvent.OnRecordingPrefixChange -> {
                fileRepo.onFilePrefixChange(event.prefix)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(AnalyticsProperty.Preference to "recording_prefix"),
                )
            }

            is AudioSettingsEvent.OnAllowExternalFiles -> {
                fileRepo.onAllowExternalFileRead(event.isEnabled)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(
                        AnalyticsProperty.Preference to "external_file_access",
                        AnalyticsProperty.Enabled to event.isEnabled,
                    ),
                )
            }

            is AudioSettingsEvent.OnExportItemPrefixChange -> {
                fileRepo.onExportItemPrefixChange(event.prefix)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(AnalyticsProperty.Preference to "export_item_prefix"),
                )
            }

            is AudioSettingsEvent.OnSetArtistName -> {
                fileRepo.onAddArtistName(event.name)
                analyticsManager.track(
                    event = AnalyticsEvent.SettingsRecordingPreferencesChanged,
                    properties = mapOf(AnalyticsProperty.Preference to "artist_name"),
                )
            }

            is AudioSettingsEvent.OnLocationPermissionResult -> analyticsManager.track(
                event = if (event.isGranted) AnalyticsEvent.LocationPermissionGranted
                else AnalyticsEvent.LocationPermissionDenied,
            )

            AudioSettingsEvent.OnPhoneStatePermissionRequested -> analyticsManager.track(event = AnalyticsEvent.PhoneStatePermissionRequested)
            AudioSettingsEvent.OnLocationPermissionRequested -> analyticsManager.track(event = AnalyticsEvent.LocationPermissionRequested)

            is AudioSettingsEvent.OnPhoneStatePermissionResult -> analyticsManager.track(
                event = if (event.isGranted) AnalyticsEvent.PhoneStatePermissionGranted
                else AnalyticsEvent.PhoneStatePermissionDenied,
            )
        }
    }

    private fun loadStorageData() = viewModelScope.launch {
        storageInfo.invoke().fold(
            onSuccess = { data -> _storageData.update { data } },
            onFailure = { err ->
                val event = UIEvents.ShowSnackBar(err.message ?: "")
                uiEvent.emit(event)
            },
        )
    }
}
