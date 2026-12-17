package com.eva.feature_transcriptions.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import com.eva.designsystem.composables.AppSheetDefaults
import com.eva.designsystem.composables.SheetTitleBar
import com.eva.designsystem.theme.RecorderAppTheme
import kotlinx.coroutines.launch
import com.eva.feature_transcriptions.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportTranscriptionSheet(
    isVisible: Boolean,
    onConfirm: (TranscriptionExportFormat, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isExportEnabled: Boolean = false,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
    ),
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
    exportFileName: String = "",
) {
    val scope = rememberCoroutineScope()
    var isExportNameDialogVisible by rememberSaveable { mutableStateOf(false) }
    var selectedExportFormat by rememberSaveable { mutableStateOf(TranscriptionExportFormat.VTT) }

    if (!isVisible) return

    ExportTranscriptionDialog(
        isVisible = isExportNameDialogVisible,
        format = selectedExportFormat,
        initialExportFileName = exportFileName,
        onConfirm = { fileName ->
            isExportNameDialogVisible = false
            onConfirm(selectedExportFormat, fileName)
        },
        onDismiss = { isExportNameDialogVisible = false },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        ExportTranscriptionSheetContent(
            onSelectFormat = { selectedExportFormat = it },
            onConfirm = { isExportNameDialogVisible = true },
            modifier = modifier,
            onDismiss = {
                scope.launch { sheetState.hide() }
                    .invokeOnCompletion { onDismiss() }
            },
            selectedFormat = selectedExportFormat,
            isActionEnabled = isExportEnabled,
            contentPadding = contentPadding,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportTranscriptionSheetContent(
    onSelectFormat: (TranscriptionExportFormat) -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    selectedFormat: TranscriptionExportFormat = TranscriptionExportFormat.VTT,
    isActionEnabled: Boolean = false,
    contentPadding: PaddingValues = AppSheetDefaults.ContentPadding,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SheetTitleBar(
            title = stringResource(R.string.transcriptions_export_sheet_title),
            subtitle = stringResource(R.string.transcriptions_export_sheet_desc),
            onDismiss = onDismiss,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            TranscriptionExportFormat.entries.forEachIndexed { index, format ->
                val isSelected = format == selectedFormat
                ListItem(
                    onCheckedChange = { onSelectFormat(format) },
                    checked = isSelected,
                    enabled = isActionEnabled,
                    shapes = ListItemDefaults.segmentedShapes(index, TranscriptionExportFormat.entries.size),
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                    leadingContent = {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            enabled = isActionEnabled,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = format.description,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = format.titleRes,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        Button(
            onClick = onConfirm,
            enabled = isActionEnabled,
            contentPadding = ButtonDefaults.contentPaddingFor(
                ButtonDefaults.MediumContainerHeight,
                false,
            ),
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.transcriptions_export_action),
                style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
            )
        }
    }
}

private val TranscriptionExportFormat.titleRes: String
    @Composable
    get() = when (this) {
        TranscriptionExportFormat.SRT -> stringResource(R.string.transcriptions_export_format_srt_title)
        TranscriptionExportFormat.VTT -> stringResource(R.string.transcriptions_export_format_vtt_title)
        TranscriptionExportFormat.LRC -> stringResource(R.string.transcriptions_export_format_lrc_title)
    }

private val TranscriptionExportFormat.description: String
    @Composable
    get() = when (this) {
        TranscriptionExportFormat.SRT -> stringResource(R.string.transcriptions_export_format_srt_desc)
        TranscriptionExportFormat.VTT -> stringResource(R.string.transcriptions_export_format_vtt_desc)
        TranscriptionExportFormat.LRC -> stringResource(R.string.transcriptions_export_format_lrc_desc)
    }


@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun ExportTranscriptionSheetPreview() = RecorderAppTheme {
    Surface(
        shape = BottomSheetDefaults.ExpandedShape,
        color = BottomSheetDefaults.ContainerColor,
    ) {
        ExportTranscriptionSheetContent(
            onSelectFormat = {},
            onConfirm = {},
            isActionEnabled = true,
            contentPadding = PaddingValues(20.dp),
        )
    }
}
