package com.eva.feature_settings.composables.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.R as UiR
import com.eva.feature_settings.R

@Composable
internal fun FilePrefixSelector(
    prefix: String,
    onPrefixChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    colors: ListItemColors = ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
    shapes: ListItemShapes = ListItemDefaults.shapes(),
) {

    var showDialog by remember { mutableStateOf(false) }

    RenamePrefixDialog(
        showDialog = showDialog,
        initialName = prefix,
        onDismiss = { showDialog = false },
        onRename = {
            onPrefixChange(it)
            showDialog = false
        },
    )

    ListItem(
        leadingContent = {
            Icon(
                painter = painterResource(UiR.drawable.ic_rename),
                contentDescription = stringResource(id = R.string.recording_settings_change_name_prefix),
            )
        },
        supportingContent = { Text(text = prefix) },
        colors = colors,
        shapes = shapes,
        modifier = modifier,
        onClick = { showDialog = true },
    ) {
        Text(
            text = stringResource(id = R.string.recording_settings_change_name_prefix),
        )
    }
}


@Composable
private fun RenamePrefixDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialName: String = "",
    properties: DialogProperties = DialogProperties(),
) {
    if (!showDialog) return

    val state = rememberTextFieldState(initialName)

    val isNameUpdateAllowed by remember(state) {
        derivedStateOf { state.text.isNotBlank() }
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        properties = properties,
    ) {
        Surface(
            shape = AlertDialogDefaults.shape,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            color = AlertDialogDefaults.containerColor,
            contentColor = contentColorFor(AlertDialogDefaults.containerColor),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(id = R.string.recording_settings_change_name_prefix),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                    modifier = Modifier.padding(12.dp),
                )
                Text(
                    text = stringResource(id = R.string.rename_recording_prefix_text),
                    color = AlertDialogDefaults.textContentColor,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                OutlinedTextField(
                    state = state,
                    label = { Text(text = stringResource(id = R.string.recording_item_prefix_label)) },
                    shape = MaterialTheme.shapes.large,
                    onKeyboardAction = {
                        if (isNameUpdateAllowed) {
                            onRename(state.text.toString())
                            it()
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                    ),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonDefaults.shape,
                            pressedShape = ButtonDefaults.pressedShape,
                        ),
                    ) {
                        Text(
                            text = stringResource(id = UiR.string.action_cancel),
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                        )
                    }
                    Button(
                        enabled = isNameUpdateAllowed,
                        onClick = { onRename(state.text.toString()) },
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonDefaults.shape,
                            pressedShape = ButtonDefaults.pressedShape,
                        ),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_set),
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                        )
                    }
                }

            }
        }
    }
}

@PreviewLightDark
@Composable
private fun RenamePrefixDialogPreview() = RecorderAppTheme {
    RenamePrefixDialog(
        showDialog = true,
        onDismiss = { },
        onRename = {},
    )
}
