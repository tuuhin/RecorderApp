package com.eva.feature_settings.composables.transcribe

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eva.feature_settings.R
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DeleteSTTModelFilesDialog(
    showDialog: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = AlertDialogDefaults.shape,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    containerColor: Color = AlertDialogDefaults.containerColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
) {

    if (!showDialog) return

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onConfirm,
                contentPadding = ButtonDefaults.SmallContentPadding,
                shapes = ButtonDefaults.shapes(
                    pressedShape = ButtonDefaults.pressedShape,
                    shape = ButtonDefaults.shape,
                ),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onError,
                    containerColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(
                    text = stringResource(UiR.string.recording_action_delete),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MinHeight),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = stringResource(UiR.string.action_cancel))
            }
        },
        icon = {
            Surface(
                shape = MaterialShapes.Bun.toShape(),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_delete),
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp),
                )
            }
        },
        title = { Text(text = stringResource(UiR.string.recording_action_delete)) },
        text = {
            Text(text = stringResource(R.string.delete_stt_model_dialog_text))
        },
        modifier = modifier,
        shape = shape,
        tonalElevation = tonalElevation,
        containerColor = containerColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        iconContentColor = iconContentColor,
    )
}
