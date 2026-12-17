package com.eva.feature_recordings.recordings.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_recordings.recordings.state.SelectableRecordings
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.recordings.domain.models.RecordedVoiceModel
import com.eva.designsystem.R
import com.eva.designsystem.composables.ListLoadingAnimation
import com.eva.designsystem.theme.RecorderAppTheme
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun RecordingsInteractiveList(
    isRecordingsLoaded: Boolean,
    selectedCategory: RecordingCategoryModel,
    categories: ImmutableList<RecordingCategoryModel>,
    recordings: ImmutableList<SelectableRecordings>,
    onItemClick: (RecordedVoiceModel) -> Unit,
    onItemSelect: (RecordedVoiceModel) -> Unit,
    onCategorySelect: (RecordingCategoryModel) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isLocalInspectionMode = LocalInspectionMode.current

    val isAnySelected by remember(recordings) {
        derivedStateOf { recordings.any { it.isSelected } }
    }

    val keys: ((Int, SelectableRecordings) -> Any)? = remember {
        if (isLocalInspectionMode) null
        else { _, device -> device.recording.id }
    }

    val contentType: ((Int, SelectableRecordings) -> Any?) = remember {
        { _, _ -> RecordedVoiceModel::class.simpleName }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Spacer(modifier = Modifier.height(2.dp))
        RecordingsCategorySelector(
            selected = selectedCategory,
            categories = categories,
            recordings = recordings,
            onCategorySelect = onCategorySelect,
            contentPadding = PaddingValues(horizontal = dimensionResource(id = R.dimen.sc_padding)),
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            thickness = 1.dp,
            modifier = Modifier.padding(horizontal = dimensionResource(id = R.dimen.sc_padding)),
        )
        ListLoadingAnimation(
            isLoaded = isRecordingsLoaded,
            items = recordings,
            contentPadding = contentPadding,
            modifier = Modifier.weight(1f),
            onDataReady = { items ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(
                        items = items,
                        key = keys,
                        contentType = contentType,
                    ) { _, record ->
                        RecordingCard(
                            music = record.recording,
                            isSelected = record.isSelected,
                            isSelectable = isAnySelected,
                            onItemClick = { onItemClick(record.recording) },
                            onItemSelect = { onItemSelect(record.recording) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                        )
                    }
                }
            },
            onNoItems = {
                EmptyRecordingsListContainer(isCategorySelected = selectedCategory != RecordingCategoryModel.ALL_CATEGORY)
            },
        )
    }
}

@PreviewLightDark
@Composable
private fun RecordingsInteractiveListRecordingsPreview() = RecorderAppTheme {
    Surface {
        RecordingsInteractiveList(
            isRecordingsLoaded = true,
            selectedCategory = RecordingCategoryModel.ALL_CATEGORY,
            categories = RecordingsPreviewFakes.FAKE_CATEGORIES_WITH_ALL_OPTION,
            recordings = RecordingsPreviewFakes.FAKE_VOICE_RECORDING_MODELS,
            onCategorySelect = {},
            onItemClick = {},
            onItemSelect = {},
        )
    }
}
