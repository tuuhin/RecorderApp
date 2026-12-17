package com.eva.feature_settings.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import com.eva.datastore.domain.models.RecorderAudioSettings
import com.eva.datastore.domain.models.RecorderFileSettings
import com.eva.feature_settings.composables.SettingsTabContent
import com.eva.feature_settings.composables.audio.AudioSettingsTabContent
import com.eva.feature_settings.composables.files.FileSettingsTabContent
import com.eva.feature_settings.composables.others.MoreSettingsTabContent
import com.eva.feature_settings.utils.AudioSettingsEvent
import com.eva.feature_settings.utils.FileSettingsChangeEvent
import com.eva.feature_settings.utils.SettingsTabs
import com.eva.inapp_language.AppLanguage
import com.eva.recordings.domain.models.DeviceTotalStorageModel
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR
import com.eva.feature_settings.R

@Composable
internal fun AudioSettingsScreen(
    audioSettings: RecorderAudioSettings,
    fileSettings: RecorderFileSettings,
    onFileSettingsChange: (FileSettingsChangeEvent) -> Unit,
    onAudioSettingsChange: (AudioSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToTranscription: () -> Unit = {},
    onNavigateToSpeechEnhancement: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToChangelog: () -> Unit = {},
    onNavigateToAppearance: () -> Unit = {},
    appLanguages: ImmutableList<AppLanguage> = persistentListOf(),
    selectedLanguageTag: String? = null,
    onLanguageSelected: (String?) -> Unit = {},
    initialTab: SettingsTabs = SettingsTabs.AUDIO_SETTINGS,
    storageModel: DeviceTotalStorageModel = DeviceTotalStorageModel(),
    navigation: @Composable () -> Unit = {},
) {

    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.app_settings_common)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { scPadding ->
        SettingsTabContent(
            initialTab = initialTab,
            audioSettings = {
                AudioSettingsTabContent(
                    settings = audioSettings,
                    onEvent = onAudioSettingsChange,
                    contentPadding = PaddingValues(all = dimensionResource(UiR.dimen.sc_padding)),
                )
            },
            filesSettings = {
                FileSettingsTabContent(
                    settings = fileSettings,
                    model = storageModel,
                    onEvent = onFileSettingsChange,
                    contentPadding = PaddingValues(all = dimensionResource(UiR.dimen.sc_padding)),
                )
            },
            othersSettings = {
                MoreSettingsTabContent(
                    onNavigateToTranscription = onNavigateToTranscription,
                    onNavigateToSpeechEnhancement = onNavigateToSpeechEnhancement,
                    onNavigateToAbout = onNavigateToAbout,
                    onNavigateToChangelog = onNavigateToChangelog,
                    appLanguages = appLanguages,
                    selectedLanguageTag = selectedLanguageTag,
                    onLanguageSelected = onLanguageSelected,
                    onNavigateToAppearance = onNavigateToAppearance,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            contentPadding = scPadding,
            modifier = Modifier.fillMaxSize(),
        )
    }
}


private class SettingsTabPreviewParams :
    CollectionPreviewParameterProvider<SettingsTabs>(SettingsTabs.entries)

@Preview
@Composable
private fun AudioSettingsScreenPreview(
    @PreviewParameter(SettingsTabPreviewParams::class)
    initialTab: SettingsTabs,
) = RecorderAppTheme {
    AudioSettingsScreen(
        audioSettings = RecorderAudioSettings(),
        fileSettings = RecorderFileSettings(),
        onAudioSettingsChange = {},
        onFileSettingsChange = {},
        onNavigateToTranscription = {},
        onNavigateToAbout = {},
        onNavigateToChangelog = {},
        initialTab = initialTab,
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.back_arrow),
            )
        },
    )
}
