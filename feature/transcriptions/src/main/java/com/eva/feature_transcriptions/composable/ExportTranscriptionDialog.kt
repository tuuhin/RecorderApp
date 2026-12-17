package com.eva.feature_transcriptions.composable

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.transcribe_offline.domain.models.TranscriptionExportFormat
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_transcriptions.R

@Composable
internal fun ExportTranscriptionDialog(
    isVisible: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    format: TranscriptionExportFormat = TranscriptionExportFormat.VTT,
    initialExportFileName: String = "",
) {
    if (!isVisible) return

    val state = rememberTextFieldState(initialText = initialExportFileName)

    val hasText by remember {
        computedStateOf { state.text.isNotBlank() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.transcriptions_export_name_dialog_title)) },
        text = {
            OutlinedTextField(
                state = state,
                label = { Text(text = stringResource(R.string.transcriptions_export_name_label)) },
                suffix = { Text(text = ".${format.extension}") },
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(state.text.toString()) },
                enabled = hasText,
            ) { Text(text = stringResource(R.string.transcriptions_export_action)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.transcriptions_cancel))
            }
        },
    )
}

@PreviewLightDark
@Composable
private fun ExportTranscriptionDialogPreview() = RecorderAppTheme {
    ExportTranscriptionDialog(
        isVisible = true,
        format = TranscriptionExportFormat.SRT,
        initialExportFileName = "Team meeting",
        onConfirm = {},
        onDismiss = {},
    )
}
