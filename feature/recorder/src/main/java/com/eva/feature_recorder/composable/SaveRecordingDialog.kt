package com.eva.feature_recorder.composable

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.DialogProperties
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_recorder.R
import com.eva.designsystem.R as UiR

@Composable
internal fun SaveRecordingDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(dismissOnClickOutside = false),
    shape: Shape = AlertDialogDefaults.shape,
    titleColor: Color = AlertDialogDefaults.titleContentColor,
    textColor: Color = AlertDialogDefaults.textContentColor,
    containerColor: Color = AlertDialogDefaults.containerColor,
) {
    val haptics = LocalHapticFeedback.current

    if (!showDialog) return

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDismiss()
                    onSave()
                },
            ) {
                Text(text = stringResource(id = R.string.dialog_action_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = UiR.string.action_cancel))
            }
        },
        title = { Text(text = stringResource(id = R.string.save_recording_dialog_title)) },
        text = {
            Text(
                text = stringResource(id = R.string.save_recording_dialog_text),
                textAlign = TextAlign.Center,
            )
        },
        modifier = modifier,
        shape = shape,
        properties = properties,
        titleContentColor = titleColor,
        textContentColor = textColor,
        containerColor = containerColor,
    )
}

@PreviewLightDark
@Composable
private fun SaveRecordingsDialogPreview() = RecorderAppTheme {
    SaveRecordingDialog(
        showDialog = true,
        onDismiss = {},
        onSave = {},
    )
}
