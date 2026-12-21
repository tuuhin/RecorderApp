package com.eva.feature_recordings.rename

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.feature_recordings.rename.state.RenameRecordingEvent
import com.eva.feature_recordings.rename.state.RenameRecordingState
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_recordings.R

@Composable
internal fun RenameRecordingsDialogContent(
    state: RenameRecordingState,
    onEvent: (RenameRecordingEvent) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.sizeIn(
            minWidth = dimensionResource(R.dimen.dialog_min_constraint_width),
            maxWidth = dimensionResource(R.dimen.dialog_min_constraint_height),
        ),
        propagateMinConstraints = true,
    ) {
        RenameRecordingDialogContent(
            state = state.textFieldState,
            errorMessage = state.errorString,
            hasError = state.hasError,
            canRename = state.canRename,
            onRename = { onEvent(RenameRecordingEvent.OnRenameRecording) },
            onCancel = onDismissRequest,
            modifier = modifier,
        )
    }
}


@Composable
private fun RenameRecordingDialogContent(
    state: TextFieldState,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    canRename: Boolean = false,
    onRename: () -> Unit = {},
    errorMessage: String = "",
    hasError: Boolean = false,
) {
    Surface(
        shape = AlertDialogDefaults.shape,
        tonalElevation = AlertDialogDefaults.TonalElevation,
        color = AlertDialogDefaults.containerColor,
        contentColor = contentColorFor(AlertDialogDefaults.containerColor),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = stringResource(id = R.string.rename_recording_dialog_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = AlertDialogDefaults.titleContentColor,
                modifier = Modifier.padding(12.dp),
            )
            Text(
                text = stringResource(id = R.string.rename_recording_dialog_text),
                color = AlertDialogDefaults.textContentColor,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                modifier = Modifier.padding(vertical = 6.dp),
            )
            OutlinedTextField(
                state = state,
                label = { Text(text = stringResource(id = UiR.string.rename_label_text)) },
                isError = hasError,
                shape = MaterialTheme.shapes.medium,
                onKeyboardAction = {
                    onRename()
                    it()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(
                visible = hasError,
                enter = slideInVertically(),
                exit = slideOutVertically(),
            ) {
                Text(text = errorMessage)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TextButton(
                    onClick = onCancel,
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonDefaults.textShape,
                        pressedShape = ButtonDefaults.pressedShape,
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                ) {
                    Text(
                        text = stringResource(id = UiR.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
                Button(
                    onClick = onRename,
                    enabled = canRename,
                    shapes = ButtonDefaults.shapes(
                        shape = ButtonDefaults.shape,
                        pressedShape = ButtonDefaults.pressedShape,
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                ) {
                    Text(
                        text = stringResource(id = R.string.rename_recording_action),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun RenameRecordingsDialogContentPreview() = RecorderAppTheme {
    RenameRecordingDialogContent(
        state = rememberTextFieldState(),
        onCancel = {},
    )
}
