package com.eva.feature_recordings.bin.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.composables.ListLoadingAnimation
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recordings.R
import com.eva.feature_recordings.bin.state.SelectableTrashRecordings
import com.eva.feature_recordings.util.RecordingsPreviewFakes
import com.eva.recordings.domain.models.TrashRecordingModel
import kotlinx.collections.immutable.ImmutableList
import com.eva.designsystem.R as UiR

@Composable
internal fun TrashRecordingsInteractiveList(
    isRecordingsLoaded: Boolean,
    recordings: ImmutableList<SelectableTrashRecordings>,
    onItemClick: (TrashRecordingModel) -> Unit,
    onItemSelect: (TrashRecordingModel) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isInspectionMode = LocalInspectionMode.current

    val isAnySelected by remember(recordings) {
        derivedStateOf { recordings.any { it.isSelected } }
    }

    val keys: ((Int, SelectableTrashRecordings) -> Any)? = remember {
        if (isInspectionMode) null
        else { _, device -> device.trashRecording.id }
    }

    val contentType: ((Int, SelectableTrashRecordings) -> Any?) = remember {
        { _, _ -> TrashRecordingModel::class.simpleName }
    }

    ListLoadingAnimation(
        isLoaded = isRecordingsLoaded,
        items = recordings,
        modifier = modifier,
        onDataReady = { items ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                stickyHeader(key = "trash_recordings_header") {
                    TrashInfoCard()
                    Spacer(modifier = Modifier.height(12.dp))
                }
                itemsIndexed(
                    items = items,
                    key = keys,
                    contentType = contentType,
                ) { idx, record ->
                    TrashRecordingsCard(
                        trashRecording = record.trashRecording,
                        isSelected = record.isSelected,
                        isSelectable = isAnySelected,
                        onClick = {
                            if (isAnySelected) onItemSelect(record.trashRecording)
                            else onItemClick(record.trashRecording)
                        },
                        onLongClick = { onItemSelect(record.trashRecording) },
                        shapes = ListItemDefaults.segmentedShapes(idx, items.size),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    )
                }
            }
        },
        onNoItems = {
            EmptyBinContainer(modifier = Modifier.fillMaxSize())
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrashInfoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(dimensionResource(UiR.dimen.sc_padding)),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = contentColorFor(containerColor),
                contentColor = containerColor,
                shape = MaterialShapes.Arch.toShape(),
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    painter = painterResource(id = UiR.drawable.ic_info),
                    contentDescription = stringResource(R.string.extras_info),
                    modifier = Modifier.padding(8.dp),
                )
            }
            Text(
                text = stringResource(R.string.recording_bin_explain_text),
                style = MaterialTheme.typography.labelLargeEmphasized,
            )
        }
    }

}

@PreviewLightDark
@Composable
private fun RecordingsInteractiveListTrashRecordingsPreview() = RecorderAppTheme {
    Surface {
        TrashRecordingsInteractiveList(
            isRecordingsLoaded = true,
            recordings = RecordingsPreviewFakes.FAKE_TRASH_RECORDINGS_MODELS,
            onItemClick = {},
            onItemSelect = {},
            contentPadding = PaddingValues(10.dp),
        )
    }
}
