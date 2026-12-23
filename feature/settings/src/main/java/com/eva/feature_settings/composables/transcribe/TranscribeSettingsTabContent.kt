package com.eva.feature_settings.composables.transcribe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eva.feature_settings.R
import com.eva.feature_settings.composables.SettingsItemTitle
import com.eva.feature_settings.utils.SpeechToTextUIModel
import com.eva.transcribe_models.domain.models.STTModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR

@Composable
internal fun TranscriptionSettingsContent(
    sttModels: ImmutableList<SpeechToTextUIModel>,
    modifier: Modifier = Modifier,
    addons: ImmutableList<SpeechToTextUIModel> = persistentListOf(),
    legacyModels: ImmutableList<SpeechToTextUIModel> = persistentListOf(),
    isTranscriptionActive: Boolean = false,
    selectedSTTModel: SpeechToTextUIModel? = null,
    onToggleTranscriptionActive: (Boolean) -> Unit = {},
    onSelectSTTModel: (STTModel) -> Unit = {},
    onUnSelectSTTModel: () -> Unit = {},
    onDownloadSTTModel: (STTModel) -> Unit = {},
    onDeleteSTTModel: (STTModel) -> Unit = {},
    onSelectInvalidModel: (STTModel) -> Unit = {},
    onRemoveAllLegacyModels: () -> Unit = {},
    onDownloadAddon: (STTModel) -> Unit = {},
    onDeleteAddon: (STTModel) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {

    val isInspectionMode = LocalInspectionMode.current
    val haptics = LocalHapticFeedback.current

    val listKey: ((Int, SpeechToTextUIModel) -> Any)? =
        remember { if (isInspectionMode) null else { _, content -> content.model.modelId } }

    val listContentType: (Int, SpeechToTextUIModel) -> Any =
        remember {
            { _, content ->
                if (isInspectionMode) 0 else content.javaClass.simpleName
            }
        }


    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            SettingsItemTitle(
                title = stringResource(R.string.recordings_settings_transcriptions_title),
                text = stringResource(R.string.recordings_settings_transcriptions_desc),
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        item {
            ListItem(
                trailingContent = {
                    Switch(
                        checked = isTranscriptionActive,
                        onCheckedChange = { isChecked ->
                            val feedback = if (isChecked) HapticFeedbackType.ToggleOn
                            else HapticFeedbackType.ToggleOff
                            haptics.performHapticFeedback(feedback)
                            onToggleTranscriptionActive(isChecked)
                        },
                    )
                },
                shapes = ListItemDefaults.shapes(MaterialTheme.shapes.extraLarge),
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Text(text = stringResource(UiR.string.option_enable))
            }
        }
        item {
            SettingsItemTitle(
                title = stringResource(R.string.stt_models_list_title),
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        itemsIndexed(
            items = sttModels,
            key = listKey,
            contentType = listContentType,
        ) { _, model ->
            STTModelOptionCard(
                sttModel = model,
                isSelected = model.model.modelId == selectedSTTModel?.model?.modelId,
                onDownload = { onDownloadSTTModel(model.model) },
                onDelete = { onDeleteSTTModel(model.model) },
                onSelect = { onSelectSTTModel(model.model) },
                onUnSelect = onUnSelectSTTModel,
                onSelectInvalid = { onSelectInvalidModel(model.model) },
                enabled = isTranscriptionActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
        }
        item {
            SettingsItemTitle(
                title = stringResource(R.string.stt_addons_section_title),
                text = stringResource(R.string.stt_addons_section_desc),
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        item {
            BundledVadAddonCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
        }
        itemsIndexed(
            items = addons,
            key = listKey,
            contentType = listContentType,
        ) { _, addon ->
            STTAddonOptionCard(
                addon = addon,
                onDownload = { onDownloadAddon(addon.model) },
                onDelete = { onDeleteAddon(addon.model) },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
        }
        if (legacyModels.isNotEmpty()) {
            item {
                VoskLegacyModelsSection(
                    legacyModels = legacyModels,
                    onDelete = onDeleteSTTModel,
                    onRemoveAll = onRemoveAllLegacyModels,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                )
            }
        }
    }
}
