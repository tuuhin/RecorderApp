package com.eva.feature_settings.composables.transcribe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import kotlin.uuid.Uuid
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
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
    onCancelModelDownload: (Uuid) -> Unit = {},
    onDeleteSTTModel: (STTModel) -> Unit = {},
    onRemoveAllLegacyModels: () -> Unit = {},
    onDownloadAddon: (STTModel) -> Unit = {},
    onDeleteAddon: (STTModel) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {

    val isInspectionMode = LocalInspectionMode.current
    val haptics = LocalHapticFeedback.current

    var sheetModelId by rememberSaveable { mutableStateOf<String?>(null) }

    val sheetModel = remember(sttModels, addons, sheetModelId) {
        val modelId = sheetModelId ?: return@remember null
        sttModels.firstOrNull { it.model.modelId == modelId }
            ?: addons.firstOrNull { it.model.modelId == modelId }
    }

    val isAddonSheet = remember(sheetModel, addons) {
        sheetModel != null && addons.any { it.model.modelId == sheetModel.model.modelId }
    }

    val listKey: ((Int, SpeechToTextUIModel) -> Any)? =
        remember { if (isInspectionMode) null else { _, content -> content.model.modelId } }

    val listContentType: (Int, SpeechToTextUIModel) -> Any =
        remember { { _, content -> if (isInspectionMode) 0 else content.javaClass.simpleName } }

    val listItemColors = ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )

    if (sheetModel != null) {
        STTModelDetailsSheet(
            sttModel = sheetModel,
            onDismiss = { sheetModelId = null },
            onDownload = {
                if (isAddonSheet) onDownloadAddon(sheetModel.model)
                else onDownloadSTTModel(sheetModel.model)
            },
            onCancelDownload = { sheetModel.downloadId?.let(onCancelModelDownload) },
            onDelete = {
                if (isAddonSheet) onDeleteAddon(sheetModel.model)
                else onDeleteSTTModel(sheetModel.model)
            },
        )
    }

    Box(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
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
            ) { index, model ->
                STTModelOptionCard(
                    sttModel = model,
                    isSelected = model.model.modelId == selectedSTTModel?.model?.modelId,
                    onDownload = { onDownloadSTTModel(model.model) },
                    onOpenDetails = { sheetModelId = model.model.modelId },
                    onSelect = { onSelectSTTModel(model.model) },
                    onUnSelect = onUnSelectSTTModel,
                    enabled = isTranscriptionActive,
                    colors = listItemColors,
                    shapes = ListItemDefaults.segmentedShapes(index, sttModels.size),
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
                    enabled = isTranscriptionActive,
                    colors = listItemColors,
                    shapes = ListItemDefaults.segmentedShapes(0, addons.size + 1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                )
            }
            itemsIndexed(
                items = addons,
                key = listKey,
                contentType = listContentType,
            ) { index, addon ->
                STTAddonOptionCard(
                    addon = addon,
                    onDownload = { onDownloadAddon(addon.model) },
                    onOpenDetails = { sheetModelId = addon.model.modelId },
                    enabled = isTranscriptionActive,
                    colors = listItemColors,
                    shapes = ListItemDefaults.segmentedShapes(index + 1, addons.size + 1),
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
}
