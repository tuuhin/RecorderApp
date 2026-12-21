package com.eva.feature_settings.screen

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.datastore.domain.models.TranscriptionSettings
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.composables.transcribe.TranscriptionSettingsContent
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.feature_settings.utils.TranscriptionSettingsEvents
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import com.eva.designsystem.R as UiR
import com.eva.feature_settings.R

@Composable
internal fun TranscriptionSettingsScreen(
    sttModels: ImmutableList<SpeechToTextUIModel>,
    legacyModels: ImmutableList<SpeechToTextUIModel>,
    addons: ImmutableList<SpeechToTextUIModel>,
    transcriptionSettings: TranscriptionSettings,
    onEvent: (TranscriptionSettingsEvents) -> Unit,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {

    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val selectedSTTModel by remember(transcriptionSettings.modelId) {
        derivedStateOf { sttModels.find { it.model.modelId == transcriptionSettings.modelId } }
    }

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(R.string.stt_settings_screen_title)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                key = SharedElementTransitionKeys.SETTINGS_TRANSCRIPTIONS_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        TranscriptionSettingsContent(
            sttModels = sttModels,
            legacyModels = legacyModels,
            addons = addons,
            isTranscriptionActive = transcriptionSettings.isEnabled,
            selectedSTTModel = selectedSTTModel,
            onToggleTranscriptionActive = { onEvent(TranscriptionSettingsEvents.OnToggleTranscriptions) },
            onSelectSTTModel = { model -> onEvent(TranscriptionSettingsEvents.OnSelectModel(model)) },
            onUnSelectSTTModel = { onEvent(TranscriptionSettingsEvents.OnSelectModel()) },
            onDownloadSTTModel = { model -> onEvent(TranscriptionSettingsEvents.OnStartModelDownload(model)) },
            onDeleteSTTModel = { model -> onEvent(TranscriptionSettingsEvents.OnDeleteDownloadedModel(model)) },
            onSelectInvalidModel = { model -> onEvent(TranscriptionSettingsEvents.OnSelectInvalidModel(model)) },
            onRemoveAllLegacyModels = { onEvent(TranscriptionSettingsEvents.OnRemoveAllLegacyModels) },
            onDownloadAddon = { addon -> onEvent(TranscriptionSettingsEvents.OnDownloadAddon(addon)) },
            onDeleteAddon = { addon -> onEvent(TranscriptionSettingsEvents.OnDeleteAddon(addon)) },
            contentPadding = PaddingValues(all = dimensionResource(UiR.dimen.sc_padding)),
            modifier = Modifier.padding(scPadding),
        )
    }
}

@PreviewLightDark
@Composable
private fun TranscriptionSettingsScreenPreview() = RecorderAppTheme {
    TranscriptionSettingsScreen(
        sttModels = SettingsPreviewFakes.STT_MODELS_LIST.toImmutableList(),
        legacyModels = persistentListOf(),
        addons = SettingsPreviewFakes.STT_ADDONS_LIST.toImmutableList(),
        transcriptionSettings = TranscriptionSettings(isEnabled = true),
        onEvent = {},
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.back_arrow),
            )
        },
    )
}
