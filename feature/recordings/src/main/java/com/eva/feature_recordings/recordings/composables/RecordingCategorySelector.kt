package com.eva.feature_recordings.recordings.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.categories.domain.models.RecordingCategoryModel
import com.eva.feature_recordings.recordings.state.SelectableRecordings
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.designsystem.theme.RecorderAppTheme
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun RecordingsCategorySelector(
    selected: RecordingCategoryModel,
    categories: ImmutableList<RecordingCategoryModel>,
    recordings: ImmutableList<SelectableRecordings>,
    onCategorySelect: (RecordingCategoryModel) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
) {
    val isLocalInspectionMode = LocalInspectionMode.current

    val keys: ((Int, RecordingCategoryModel) -> Any)? = remember {
        if (isLocalInspectionMode) null
        else { _, category -> category.id }
    }

    val contentType: ((Int, RecordingCategoryModel) -> Any?) = remember {
        { _, _ -> RecordingCategoryModel::class.simpleName }
    }

    val selectedCategoryRecordingsCount by remember(selected, recordings) {
        derivedStateOf {
            recordings.count { it.recording.categoryId == selected.id }
        }
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        itemsIndexed(
            items = categories,
            key = keys,
            contentType = contentType,
        ) { idx, category ->
            RecordingCategoryChipSelectorChip(
                category = category,
                isSelected = selected == category,
                selectedCategoryRecordingsCount = selectedCategoryRecordingsCount,
                onClick = { onCategorySelect(category) },
                index = idx,
                totalNumberOfItems = categories.size,
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun RecordingsCategorySelectorPreview() = RecorderAppTheme {
    Surface {
        RecordingsCategorySelector(
            selected = RecordingCategoryModel.ALL_CATEGORY,
            categories = RecordingsPreviewFakes.FAKE_CATEGORIES_WITH_ALL_OPTION,
            recordings = RecordingsPreviewFakes.FAKE_VOICE_RECORDING_MODELS,
            onCategorySelect = {},
        )
    }
}
