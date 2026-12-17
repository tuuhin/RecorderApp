package com.eva.feature_player.bookmarks.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_player.R

@Composable
internal fun AddBookmarkDialogContent(
    isUpdate: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    textFieldState: TextFieldState = rememberTextFieldState(),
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

            val text = if (isUpdate) stringResource(R.string.update_bookmark_dialog_title)
            else stringResource(id = R.string.add_bookmark_dialog_title)

            Text(
                text = text,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = AlertDialogDefaults.titleContentColor,
                modifier = Modifier.padding(12.dp),
            )
            OutlinedTextField(
                state = textFieldState,
                placeholder = {
                    Text(
                        text = stringResource(R.string.option_text_field),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                shape = MaterialTheme.shapes.large,
                textStyle = MaterialTheme.typography.bodyMediumEmphasized,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                onKeyboardAction = {
                    onConfirm(textFieldState.text.toString())
                    it()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                ) {
                    Text(
                        text = stringResource(id = UiR.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
                Button(
                    onClick = { onConfirm(textFieldState.text.toString()) },
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                ) {
                    val buttonText = if (isUpdate) stringResource(R.string.menu_option_update)
                    else stringResource(id = UiR.string.menu_option_create)
                    Text(
                        text = buttonText,
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AddBookmarkDialogContentPreview() = RecorderAppTheme {
    AddBookmarkDialogContent(
        isUpdate = true,
        onConfirm = {},
        onDismiss = {},
    )
}
